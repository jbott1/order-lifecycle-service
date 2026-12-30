package io.github.jbott1.orderlifecycle;

/** What we currently believe about an order. */
public enum OrderStatus {
    /** Sent to the broker. No reply yet. */
    PENDING_SUBMIT,
    /** The broker confirmed the order. Nothing has filled. */
    ACCEPTED,
    PARTIALLY_FILLED,
    FILLED,
    /** We asked to cancel. Fills can still arrive. */
    CANCEL_PENDING,
    /** The broker confirmed the cancel. Some quantity may already have filled. */
    CANCELLED,
    REJECTED,
    /** The broker never replied. The order may or may not exist there. */
    UNKNOWN
}
