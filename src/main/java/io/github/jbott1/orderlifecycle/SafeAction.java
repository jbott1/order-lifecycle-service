package io.github.jbott1.orderlifecycle;

/**
 * What the caller may safely do next.
 *
 * <p>There is deliberately no RESUBMIT. Sending an order again when the first one may exist can buy twice.
 */
public enum SafeAction {
    /** More events are expected. */
    WAIT,
    /** Ask the broker what it believes before doing anything else. */
    RECONCILE,
    /** The order is finished. */
    NONE
}
