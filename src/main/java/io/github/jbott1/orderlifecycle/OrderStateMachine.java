package io.github.jbott1.orderlifecycle;

/**
 * Decides how an event changes an order.
 *
 * <p>Both methods must be pure: no clock, no I/O and no stored state. The rules are in {@code docs/contract.md}.
 */
public final class OrderStateMachine {

    /** Applies one event. Never throws because an event is late, repeated or contradictory. */
    public Transition apply(Order order, OrderEvent event) {
        throw new UnsupportedOperationException("Not written yet. Start with docs/guide.md, step 1.");
    }

    /** Says what is safe to do with the order now. */
    public SafeAction nextAction(Order order) {
        throw new UnsupportedOperationException("Not written yet. See docs/guide.md, step 6.");
    }
}
