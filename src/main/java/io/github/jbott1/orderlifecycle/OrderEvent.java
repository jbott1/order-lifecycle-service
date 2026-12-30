package io.github.jbott1.orderlifecycle;

import java.util.Objects;

/**
 * Something that happened to an order.
 *
 * <p>Sealed, so a {@code switch} over events fails to compile when a new event is not handled.
 * The event ID identifies one event. The same ID arriving again is a redelivery.
 */
public sealed interface OrderEvent {

    String eventId();

    /** The broker confirmed the order. */
    record Acknowledged(String eventId) implements OrderEvent {
        public Acknowledged {
            requireId(eventId);
        }
    }

    /** The broker refused the order. */
    record Rejected(String eventId, String reason) implements OrderEvent {
        public Rejected {
            requireId(eventId);
            Objects.requireNonNull(reason, "reason");
        }
    }

    /** Some quantity traded. The quantity belongs to this fill only. It is not a running total. */
    record Filled(String eventId, long quantity) implements OrderEvent {
        public Filled {
            requireId(eventId);
            if (quantity <= 0) {
                throw new IllegalArgumentException("fill quantity must be positive");
            }
        }
    }

    /** We asked the broker to cancel. This comes from our side. */
    record CancelRequested(String eventId) implements OrderEvent {
        public CancelRequested {
            requireId(eventId);
        }
    }

    /** The broker confirmed the cancel. */
    record Cancelled(String eventId) implements OrderEvent {
        public Cancelled {
            requireId(eventId);
        }
    }

    /** We waited too long for the broker's first reply. This comes from our side. */
    record AcknowledgementTimedOut(String eventId) implements OrderEvent {
        public AcknowledgementTimedOut {
            requireId(eventId);
        }
    }

    private static void requireId(String eventId) {
        if (eventId == null || eventId.isBlank()) {
            throw new IllegalArgumentException("event ID is required");
        }
    }
}
