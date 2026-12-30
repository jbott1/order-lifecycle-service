"""One change to one order, as the Java order service reports it."""

from dataclasses import dataclass
from datetime import datetime


class UnreadableChange(ValueError):
    """The message can never be read, so trying again will not help."""


@dataclass(frozen=True)
class OrderChange:
    order_id: str
    sequence: int
    event_id: str | None
    event_type: str
    outcome: str
    status: str
    quantity: int
    filled_quantity: int
    needs_reconciliation: bool
    changed_at: datetime


def parse_change(message: bytes | None) -> OrderChange:
    """Reads one JSON message. Raises UnreadableChange when it breaks a rule in contract.md."""
    raise NotImplementedError("Not written yet. See guide.md, step 2.")
