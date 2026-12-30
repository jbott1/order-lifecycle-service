"""Step 2. Reading a change: python -m pytest tests/test_2_reading.py"""

import json
from datetime import UTC, datetime, timedelta

import pytest

from order_history.change import OrderChange, UnreadableChange, parse_change

GOOD = {
    "orderId": "order-1",
    "sequence": 2,
    "eventId": "event-2",
    "eventType": "FILLED",
    "outcome": "APPLIED",
    "status": "PARTIALLY_FILLED",
    "quantity": 100,
    "filledQuantity": 40,
    "needsReconciliation": False,
    "changedAt": "2026-01-05T14:32:00.250Z",
}


def message(**different) -> bytes:
    return json.dumps(GOOD | different).encode()


def test_a_good_message_becomes_a_change():
    assert parse_change(message()) == OrderChange(
        order_id="order-1",
        sequence=2,
        event_id="event-2",
        event_type="FILLED",
        outcome="APPLIED",
        status="PARTIALLY_FILLED",
        quantity=100,
        filled_quantity=40,
        needs_reconciliation=False,
        changed_at=datetime(2026, 1, 5, 14, 32, 0, 250_000, tzinfo=UTC),
    )


def test_the_first_change_has_no_event_id():
    assert parse_change(message(sequence=0, eventId=None)).event_id is None


def test_a_new_field_is_ignored():
    assert parse_change(message(addedNextYear="hello")) == parse_change(message())


def test_times_are_converted_to_utc():
    changed_at = parse_change(message(changedAt="2026-01-05T09:32:00-05:00")).changed_at
    assert changed_at == datetime(2026, 1, 5, 14, 32, tzinfo=UTC)
    assert changed_at.utcoffset() == timedelta(0)


@pytest.mark.parametrize("raw", [None, b"", b"not json", b"\xff\xfe", b"[]", b'"text"', b"null"])
def test_a_message_that_is_not_a_json_object_is_unreadable(raw):
    with pytest.raises(UnreadableChange):
        parse_change(raw)


@pytest.mark.parametrize("field", GOOD)
def test_a_missing_field_is_unreadable(field):
    with pytest.raises(UnreadableChange):
        parse_change(json.dumps({name: value for name, value in GOOD.items() if name != field}).encode())


@pytest.mark.parametrize(
    ("field", "value"),
    [
        ("orderId", ""),
        ("orderId", 7),
        ("orderId", None),
        ("sequence", -1),
        ("sequence", "2"),
        ("sequence", 2.5),
        ("sequence", True),
        ("eventId", 7),
        ("status", None),
        ("quantity", 0),
        ("filledQuantity", -1),
        ("filledQuantity", 101),
        ("needsReconciliation", "false"),
        ("needsReconciliation", 0),
        ("changedAt", "yesterday"),
        ("changedAt", 1767623520),
        ("changedAt", "2026-01-05T14:32:00"),
    ],
)
def test_a_wrong_value_is_unreadable(field, value):
    with pytest.raises(UnreadableChange):
        parse_change(message(**{field: value}))
