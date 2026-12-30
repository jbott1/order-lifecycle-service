import os
from datetime import UTC, datetime, timedelta

import pytest
from moto import mock_aws

from order_history.change import OrderChange
from order_history.database import TABLES, connect, create_tables
from order_history.store import OrderHistoryStore

START = datetime(2026, 1, 5, 14, 30, tzinfo=UTC)

STEPS = [
    ("PENDING_SUBMIT", 0, "SUBMITTED"),
    ("ACCEPTED", 0, "ACKNOWLEDGED"),
    ("PARTIALLY_FILLED", 40, "FILLED"),
    ("FILLED", 100, "FILLED"),
]


def change(sequence: int, order_id: str = "order-1", **different) -> OrderChange:
    """Change number `sequence` in the life of an ordinary order. Later changes have later times."""
    status, filled, event_type = STEPS[min(sequence, 3)]
    values = {
        "order_id": order_id,
        "sequence": sequence,
        "event_id": f"event-{sequence}" if sequence else None,
        "event_type": event_type,
        "outcome": "APPLIED",
        "status": status,
        "quantity": 100,
        "filled_quantity": filled,
        "needs_reconciliation": False,
        "changed_at": START + timedelta(minutes=sequence),
    }
    return OrderChange(**(values | different))


@pytest.fixture
def dynamodb(monkeypatch):
    """A fresh, empty database for each test.

    It is a stand-in that runs inside the tests, so Docker is not needed.
    Set TEST_REAL_DYNAMODB=1 to use the DynamoDB container from compose.yaml instead.
    """
    monkeypatch.delenv("ORDER_HISTORY_DATABASE", raising=False)
    if os.environ.get("TEST_REAL_DYNAMODB"):
        database = connect()
        for table in TABLES:
            if table["TableName"] in {existing.name for existing in database.tables.all()}:
                database.Table(table["TableName"]).delete()
        create_tables(database)
        yield database
    else:
        with mock_aws():
            monkeypatch.setattr("order_history.database.LOCAL_ENDPOINT", None)
            database = connect()
            create_tables(database)
            yield database


@pytest.fixture
def store(dynamodb) -> OrderHistoryStore:
    return OrderHistoryStore(dynamodb)
