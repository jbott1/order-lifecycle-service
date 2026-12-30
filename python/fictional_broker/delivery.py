"""Turns a tidy list of events into the messy one a real network could deliver."""

from collections.abc import Sequence

from fictional_broker.events import BrokerEvent


def deliver(
    events: Sequence[BrokerEvent],
    *,
    seed: int,
    repeat_chance: float = 0.3,
    max_overtakes: int = 3,
) -> list[BrokerEvent]:
    """Repeats and reorders events. The rules are under "Fictional broker" in contract.md."""
    raise NotImplementedError("Not written yet. Start with guide.md, step 1.")
