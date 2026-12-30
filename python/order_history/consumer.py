"""Moves changes from Kafka into the store."""

from typing import Protocol

from order_history.store import OrderHistoryStore


class Message(Protocol):
    def value(self) -> bytes | None: ...


class Source(Protocol):
    def next(self) -> Message | None:
        """Waits briefly for a message. None means that nothing arrived."""

    def commit(self, message: Message) -> None:
        """Tells Kafka never to send this message to us again."""


class DeadLetters(Protocol):
    def send(self, message: Message, reason: str) -> None:
        """Keeps an unreadable message where a person can look at it."""


def handle_next(source: Source, store: OrderHistoryStore, dead_letters: DeadLetters) -> bool:
    """Handles at most one message. Returns False when nothing arrived."""
    raise NotImplementedError("Not written yet. See guide.md, step 5.")
