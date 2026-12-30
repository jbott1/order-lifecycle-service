package io.github.jbott1.orderlifecycle.service;

import io.github.jbott1.orderlifecycle.Order;
import io.github.jbott1.orderlifecycle.OrderEvent;
import io.github.jbott1.orderlifecycle.OrderStateMachine;
import io.github.jbott1.orderlifecycle.OrderStatus;
import io.github.jbott1.orderlifecycle.SafeAction;
import io.github.jbott1.orderlifecycle.Transition;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** The HTTP API. This class is complete and works once {@link OrderStore} does. */
@RestController
@RequestMapping("/orders")
public class OrderController {

    private final OrderStore store;
    private final OrderStateMachine machine = new OrderStateMachine();

    public OrderController(OrderStore store) {
        this.store = store;
    }

    public record NewOrder(@NotBlank String orderId, @Positive long quantity) {}

    public enum EventType { ACKNOWLEDGED, REJECTED, FILLED, CANCEL_REQUESTED, CANCELLED, ACKNOWLEDGEMENT_TIMED_OUT }

    /** The quantity is for a fill and the reason is for a rejection. */
    public record NewEvent(@NotBlank String eventId, @NotNull EventType type, Long quantity, String reason) {

        OrderEvent toEvent() {
            if ((type == EventType.FILLED) != (quantity != null)) {
                throw new InvalidEventException("quantity is required for a fill and not allowed otherwise");
            }
            if ((type == EventType.REJECTED) != (reason != null)) {
                throw new InvalidEventException("reason is required for a rejection and not allowed otherwise");
            }
            if (quantity != null && quantity <= 0) {
                throw new InvalidEventException("quantity must be positive");
            }
            return switch (type) {
                case ACKNOWLEDGED -> new OrderEvent.Acknowledged(eventId);
                case REJECTED -> new OrderEvent.Rejected(eventId, reason);
                case FILLED -> new OrderEvent.Filled(eventId, quantity);
                case CANCEL_REQUESTED -> new OrderEvent.CancelRequested(eventId);
                case CANCELLED -> new OrderEvent.Cancelled(eventId);
                case ACKNOWLEDGEMENT_TIMED_OUT -> new OrderEvent.AcknowledgementTimedOut(eventId);
            };
        }
    }

    public record OrderView(
            String orderId,
            long quantity,
            long filledQuantity,
            OrderStatus status,
            boolean needsReconciliation,
            SafeAction nextAction) {}

    public record EventResult(Transition.Outcome outcome, OrderView order) {}

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public OrderView submit(@Valid @RequestBody NewOrder request) {
        return view(store.submit(request.orderId(), request.quantity()));
    }

    @GetMapping("/{orderId}")
    public OrderView find(@PathVariable String orderId) {
        return view(store.find(orderId));
    }

    @PostMapping("/{orderId}/events")
    public EventResult record(@PathVariable String orderId, @Valid @RequestBody NewEvent request) {
        Transition result = store.record(orderId, request.toEvent());
        return new EventResult(result.outcome(), view(result.order()));
    }

    @GetMapping("/{orderId}/history")
    public List<HistoryEntry> history(@PathVariable String orderId) {
        return store.history(orderId);
    }

    private OrderView view(Order order) {
        return new OrderView(
                order.orderId(),
                order.quantity(),
                order.filledQuantity(),
                order.status(),
                order.needsReconciliation(),
                machine.nextAction(order));
    }

    static class InvalidEventException extends RuntimeException {
        InvalidEventException(String message) {
            super(message);
        }
    }

    @ExceptionHandler
    ProblemDetail notFound(OrderNotFoundException problem) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, problem.getMessage());
    }

    @ExceptionHandler
    ProblemDetail alreadyExists(OrderAlreadyExistsException problem) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, problem.getMessage());
    }

    @ExceptionHandler
    ProblemDetail busy(OrderBusyException problem) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.SERVICE_UNAVAILABLE, problem.getMessage());
    }

    @ExceptionHandler
    ProblemDetail invalid(InvalidEventException problem) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, problem.getMessage());
    }
}
