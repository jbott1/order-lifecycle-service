package io.github.jbott1.orderlifecycle;

import java.util.Objects;

/** The order after an event, and what the event did. */
public record Transition(Order order, Outcome outcome) {

    public Transition {
        Objects.requireNonNull(order, "order");
        Objects.requireNonNull(outcome, "outcome");
    }

    public enum Outcome {
        /** The event changed the status or the filled quantity. */
        APPLIED,
        /** We had already handled this event ID. Nothing changed. */
        DUPLICATE,
        /** A valid event that arrived too late to matter. Status and filled quantity did not change. */
        STALE,
        /** The event contradicts what we know. Status and filled quantity did not change. */
        CONFLICT
    }
}
