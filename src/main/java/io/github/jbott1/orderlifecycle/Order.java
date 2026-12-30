package io.github.jbott1.orderlifecycle;

import java.util.Objects;
import java.util.Set;

/**
 * An immutable snapshot of one order.
 *
 * @param needsReconciliation true once the broker has told us something that cannot be right
 * @param seenEventIds every event already handled, used to detect redelivery
 */
public record Order(
        String orderId,
        long quantity,
        long filledQuantity,
        OrderStatus status,
        boolean needsReconciliation,
        Set<String> seenEventIds) {

    public Order {
        if (orderId == null || orderId.isBlank()) {
            throw new IllegalArgumentException("order ID is required");
        }
        if (quantity <= 0) {
            throw new IllegalArgumentException("quantity must be positive");
        }
        if (filledQuantity < 0 || filledQuantity > quantity) {
            throw new IllegalArgumentException("filled quantity must be between 0 and " + quantity);
        }
        Objects.requireNonNull(status, "status");
        seenEventIds = Set.copyOf(seenEventIds);
    }

    /** A new order, just sent to the broker. */
    public static Order submitted(String orderId, long quantity) {
        return new Order(orderId, quantity, 0, OrderStatus.PENDING_SUBMIT, false, Set.of());
    }
}
