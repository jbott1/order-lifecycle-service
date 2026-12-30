"""Step 4. Searching across orders: python -m pytest tests/test_4_searching.py"""

from datetime import timedelta

from conftest import START, change

from order_history.database import LATEST_TABLE


def ids(changes):
    return [found.order_id for found in changes]


def test_an_order_is_found_by_its_status(store):
    store.save(change(3))
    assert store.with_status("FILLED") == [change(3)]


def test_an_order_is_found_only_by_the_status_it_has_now(store):
    for sequence in range(4):
        store.save(change(sequence))
    assert store.with_status("ACCEPTED") == []
    assert store.with_status("FILLED") == [change(3)]


def test_a_late_older_change_does_not_move_the_order_back(store):
    store.save(change(3))
    store.save(change(1))
    assert store.with_status("ACCEPTED") == []
    assert store.with_status("FILLED") == [change(3)]
    assert len(store.history("order-1")) == 2


def test_the_most_recently_changed_order_comes_first(store):
    for minute, order_id in [(5, "b"), (9, "c"), (1, "a")]:
        store.save(change(1, order_id, changed_at=START + timedelta(minutes=minute)))
    assert ids(store.with_status("ACCEPTED")) == ["c", "b", "a"]


def test_a_part_of_a_second_still_sorts_correctly(store):
    store.save(change(1, "later", changed_at=START + timedelta(milliseconds=500)))
    store.save(change(1, "earlier", changed_at=START))
    assert ids(store.with_status("ACCEPTED")) == ["later", "earlier"]


def test_only_orders_that_need_reconciliation_are_listed(store):
    store.save(change(1, "fine"))
    store.save(change(2, "older", needs_reconciliation=True))
    store.save(change(3, "newer", needs_reconciliation=True))
    assert ids(store.to_reconcile()) == ["newer", "older"]


def test_a_search_returns_no_more_than_the_limit(store):
    for number in range(5):
        store.save(change(3, f"order-{number}", needs_reconciliation=True))
    assert len(store.with_status("FILLED", limit=2)) == 2
    assert len(store.to_reconcile(limit=3)) == 3


def test_saving_again_repairs_a_save_that_stopped_halfway(store, dynamodb):
    # The service died after writing the history but before writing the latest state.
    store.save(change(3))
    dynamodb.Table(LATEST_TABLE).delete_item(Key={"order_id": "order-1"})

    store.save(change(3))

    assert store.with_status("FILLED") == [change(3)]
    assert store.history("order-1") == [change(3)]
