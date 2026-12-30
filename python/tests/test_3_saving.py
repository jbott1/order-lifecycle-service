"""Step 3. Saving, and reading one order back: python -m pytest tests/test_3_saving.py"""

from conftest import change


def test_a_saved_change_comes_back_the_same(store):
    store.save(change(1))
    assert store.history("order-1") == [change(1)]


def test_numbers_come_back_as_whole_numbers(store):
    store.save(change(2))
    saved = store.history("order-1")[0]
    assert [type(saved.sequence), type(saved.quantity), type(saved.filled_quantity)] == [int, int, int]


def test_a_missing_event_id_and_a_reconciliation_flag_survive(store):
    first = change(0, needs_reconciliation=True)
    store.save(first)
    assert store.history("order-1") == [first]


def test_an_unknown_order_has_no_history(store):
    assert store.history("nobody") == []


def test_orders_are_kept_apart(store):
    store.save(change(1, "order-1"))
    store.save(change(1, "order-2"))
    assert store.history("order-2") == [change(1, "order-2")]


def test_a_repeated_change_is_kept_once(store):
    for _ in range(3):
        store.save(change(1))
    assert store.history("order-1") == [change(1)]


def test_changes_that_arrive_out_of_order_are_listed_in_order(store):
    for sequence in (10, 2, 9, 0, 1):
        store.save(change(sequence))
    assert [saved.sequence for saved in store.history("order-1")] == [0, 1, 2, 9, 10]


def test_a_long_history_is_complete(store):
    # DynamoDB returns at most 1 MB per answer. The long text push this order past that.
    long_text = "x" * 100_000
    for sequence in range(12):
        store.save(change(sequence, event_type=long_text))
    assert [saved.sequence for saved in store.history("order-1")] == list(range(12))
