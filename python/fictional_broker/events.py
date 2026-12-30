"""The events the fictional broker sends. The types match OrderEvent in the Java code."""

from dataclasses import dataclass


@dataclass(frozen=True)
class BrokerEvent:
    order_id: str
    event_id: str
    type: str
    quantity: int | None = None
    """Set only on a fill. It belongs to that fill and is not a running total."""


def example_orders(count: int) -> list[BrokerEvent]:
    """Events in the order a well-behaved broker would send them. Each order is for 100 units."""
    events = []
    for number in range(1, count + 1):
        order_id = f"order-{number:03}"
        fills = [100] if number % 3 == 0 else [40, 60]
        events.append(BrokerEvent(order_id, f"{order_id}-ack", "ACKNOWLEDGED"))
        events += [
            BrokerEvent(order_id, f"{order_id}-fill-{i}", "FILLED", quantity)
            for i, quantity in enumerate(fills, start=1)
        ]
    return events
