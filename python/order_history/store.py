"""Saves order changes and answers the searches."""

from order_history.change import OrderChange
from order_history.database import HISTORY_TABLE, LATEST_TABLE


class OrderHistoryStore:
    def __init__(self, dynamodb):
        self._history = dynamodb.Table(HISTORY_TABLE)
        self._latest = dynamodb.Table(LATEST_TABLE)

    def save(self, change: OrderChange) -> None:
        """Records a change. Safe to call again with the same change, and in any order."""
        raise NotImplementedError("Not written yet. See guide.md, step 3.")

    def history(self, order_id: str) -> list[OrderChange]:
        """Every change to one order, lowest sequence first. Empty when the order is not known."""
        raise NotImplementedError("Not written yet. See guide.md, step 3.")

    def with_status(self, status: str, limit: int = 20) -> list[OrderChange]:
        """The newest change of each order that has this status now, most recently changed first."""
        raise NotImplementedError("Not written yet. See guide.md, step 4.")

    def to_reconcile(self, limit: int = 20) -> list[OrderChange]:
        """The newest change of each order that needs reconciliation, most recently changed first."""
        raise NotImplementedError("Not written yet. See guide.md, step 4.")
