"""Step 6. The searches over HTTP. api.py is already written, so these pass once steps 3 and 4 do."""

import pytest
from conftest import change
from fastapi.testclient import TestClient

from order_history.api import create_app


@pytest.fixture
def client(store):
    store.save(change(1))
    store.save(change(2, needs_reconciliation=True))
    return TestClient(create_app(store))


def test_the_history_of_one_order(client):
    answer = client.get("/orders/order-1/history")
    assert answer.status_code == 200
    assert [item["sequence"] for item in answer.json()] == [1, 2]


def test_an_unknown_order_is_not_found(client):
    assert client.get("/orders/nobody/history").status_code == 404


def test_orders_by_status(client):
    answer = client.get("/orders", params={"status": "PARTIALLY_FILLED"}).json()
    assert [(item["order_id"], item["filled_quantity"]) for item in answer] == [("order-1", 40)]


def test_orders_to_reconcile(client):
    assert [item["order_id"] for item in client.get("/orders/to-reconcile").json()] == ["order-1"]


def test_a_huge_limit_is_refused(client):
    assert client.get("/orders", params={"status": "FILLED", "limit": 5000}).status_code == 422
