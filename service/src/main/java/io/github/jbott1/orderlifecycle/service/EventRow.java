package io.github.jbott1.orderlifecycle.service;

import io.github.jbott1.orderlifecycle.OrderEvent;

/** An event as the {@code order_events} table stores it. */
record EventRow(String type, Long fillQuantity, String rejectReason) {

    static EventRow of(OrderEvent event) {
        return switch (event) {
            case OrderEvent.Acknowledged e -> new EventRow("ACKNOWLEDGED", null, null);
            case OrderEvent.Rejected e -> new EventRow("REJECTED", null, e.reason());
            case OrderEvent.Filled e -> new EventRow("FILLED", e.quantity(), null);
            case OrderEvent.CancelRequested e -> new EventRow("CANCEL_REQUESTED", null, null);
            case OrderEvent.Cancelled e -> new EventRow("CANCELLED", null, null);
            case OrderEvent.AcknowledgementTimedOut e -> new EventRow("ACKNOWLEDGEMENT_TIMED_OUT", null, null);
        };
    }
}
