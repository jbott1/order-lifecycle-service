package io.github.jbott1.orderlifecycle;

import static io.github.jbott1.orderlifecycle.OrderStatus.*;
import static io.github.jbott1.orderlifecycle.Transition.Outcome.*;
import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.jbott1.orderlifecycle.OrderEvent.AcknowledgementTimedOut;
import io.github.jbott1.orderlifecycle.OrderEvent.Acknowledged;
import io.github.jbott1.orderlifecycle.OrderEvent.CancelRequested;
import io.github.jbott1.orderlifecycle.OrderEvent.Cancelled;
import io.github.jbott1.orderlifecycle.OrderEvent.Filled;
import io.github.jbott1.orderlifecycle.OrderEvent.Rejected;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

/** Each nested class is one section of docs/contract.md. Work through them in order. */
class OrderStateMachineTest {

    private static final Acknowledged ACK = new Acknowledged("ack");
    private static final Rejected REJECT = new Rejected("reject", "not enough funds");
    private static final CancelRequested CANCEL_REQUEST = new CancelRequested("cancel-request");
    private static final Cancelled CANCELLED_BY_BROKER = new Cancelled("cancelled");
    private static final AcknowledgementTimedOut TIMEOUT = new AcknowledgementTimedOut("timeout");

    private final OrderStateMachine machine = new OrderStateMachine();

    @Nested
    @DisplayName("1. Normal path")
    class NormalPath {

        @Test
        void acknowledgementAcceptsTheOrder() {
            assertResult(after(ACK), APPLIED, ACCEPTED, 0);
        }

        @Test
        void rejectionEndsTheOrder() {
            assertResult(after(REJECT), APPLIED, REJECTED, 0);
        }

        @Test
        void fillsAddUpUntilTheOrderIsFilled() {
            assertResult(after(ACK, fill("f1", 40)), APPLIED, PARTIALLY_FILLED, 40);
            assertResult(after(ACK, fill("f1", 40), fill("f2", 60)), APPLIED, FILLED, 100);
        }

        @Test
        void theOriginalOrderIsNotChanged() {
            Order original = newOrder();
            machine.apply(original, ACK);
            assertEquals(newOrder(), original);
        }
    }

    @Nested
    @DisplayName("2. Duplicates")
    class Duplicates {

        @Test
        void aRepeatedFillIsCountedOnce() {
            Order once = after(ACK, fill("f1", 40)).order();
            Transition again = machine.apply(once, fill("f1", 40));
            assertEquals(new Transition(once, DUPLICATE), again);
        }

        @Test
        void twoFillsOfTheSameSizeBothCount() {
            assertResult(after(ACK, fill("f1", 40), fill("f2", 40)), APPLIED, PARTIALLY_FILLED, 80);
        }

        @Test
        void aRepeatedStaleEventIsADuplicate() {
            assertEquals(DUPLICATE, after(fill("f1", 40), ACK, ACK).outcome());
        }
    }

    @Nested
    @DisplayName("3. Out of order")
    class OutOfOrder {

        @Test
        void aFillCanArriveBeforeTheAcknowledgement() {
            assertResult(after(fill("f1", 40)), APPLIED, PARTIALLY_FILLED, 40);
        }

        @Test
        void aLateAcknowledgementDoesNotMoveTheOrderBackwards() {
            assertResult(after(fill("f1", 40), ACK), STALE, PARTIALLY_FILLED, 40);
        }

        static List<List<OrderEvent>> everyArrivalOrder() {
            OrderEvent a = ACK;
            OrderEvent b = fill("f1", 30);
            OrderEvent c = fill("f2", 70);
            return List.of(
                    List.of(a, b, c), List.of(a, c, b), List.of(b, a, c),
                    List.of(b, c, a), List.of(c, a, b), List.of(c, b, a));
        }

        @ParameterizedTest
        @MethodSource("everyArrivalOrder")
        void everyArrivalOrderEndsInTheSameState(List<OrderEvent> events) {
            Order expected = after(ACK, fill("f1", 30), fill("f2", 70)).order();
            assertEquals(expected, after(events.toArray(OrderEvent[]::new)).order());
        }
    }

    @Nested
    @DisplayName("4. Cancel and fill races")
    class CancelRaces {

        @Test
        void aCancelRequestWaitsForTheBroker() {
            assertResult(after(ACK, CANCEL_REQUEST), APPLIED, CANCEL_PENDING, 0);
        }

        @Test
        void aPartialFillDuringACancelKeepsTheCancelPending() {
            assertResult(after(ACK, CANCEL_REQUEST, fill("f1", 40)), APPLIED, CANCEL_PENDING, 40);
        }

        @Test
        void aFullFillBeatsTheCancel() {
            assertResult(after(ACK, CANCEL_REQUEST, fill("f1", 100)), APPLIED, FILLED, 100);
            assertResult(after(ACK, CANCEL_REQUEST, fill("f1", 100), CANCELLED_BY_BROKER), STALE, FILLED, 100);
        }

        @Test
        void aCancelledOrderKeepsWhatAlreadyFilled() {
            assertResult(
                    after(ACK, fill("f1", 40), CANCEL_REQUEST, CANCELLED_BY_BROKER), APPLIED, CANCELLED, 40);
        }

        @Test
        void aCancelRequestAfterTheOrderIsFilledIsStale() {
            assertResult(after(ACK, fill("f1", 100), CANCEL_REQUEST), STALE, FILLED, 100);
        }

        @Test
        void aLateFillAfterTheCancelIsStillRecorded() {
            assertResult(
                    after(ACK, CANCEL_REQUEST, CANCELLED_BY_BROKER, fill("f1", 40)), APPLIED, CANCELLED, 40);
        }

        @Test
        void aLateFillThatCompletesACancelledOrderMakesItFilled() {
            assertResult(
                    after(ACK, CANCEL_REQUEST, CANCELLED_BY_BROKER, fill("f1", 100)), APPLIED, FILLED, 100);
        }
    }

    @Nested
    @DisplayName("5. Lost acknowledgement and contradictions")
    class UnknownAndConflict {

        @Test
        void silenceMakesTheOrderUnknown() {
            assertResult(after(TIMEOUT), APPLIED, UNKNOWN, 0);
        }

        @Test
        void aLateReplyResolvesAnUnknownOrder() {
            assertAll(
                    () -> assertResult(after(TIMEOUT, ACK), APPLIED, ACCEPTED, 0),
                    () -> assertResult(after(TIMEOUT, REJECT), APPLIED, REJECTED, 0),
                    () -> assertResult(after(TIMEOUT, fill("f1", 40)), APPLIED, PARTIALLY_FILLED, 40));
        }

        @Test
        void aTimeoutAfterTheBrokerRepliedIsStale() {
            assertResult(after(ACK, TIMEOUT), STALE, ACCEPTED, 0);
        }

        @Test
        void anOverfillIsAConflictAndIsNotCounted() {
            Transition result = after(ACK, fill("f1", 80), fill("f2", 30));
            assertResult(result, CONFLICT, PARTIALLY_FILLED, 80);
            assertTrue(result.order().needsReconciliation());
        }

        @Test
        void aRejectionAfterAFillIsAConflict() {
            Transition result = after(fill("f1", 40), REJECT);
            assertResult(result, CONFLICT, PARTIALLY_FILLED, 40);
            assertTrue(result.order().needsReconciliation());
        }

        @Test
        void aLaterNormalEventDoesNotHideAConflict() {
            Transition result = after(ACK, fill("f1", 80), fill("f2", 30), fill("f3", 20));
            assertResult(result, APPLIED, FILLED, 100);
            assertTrue(result.order().needsReconciliation());
        }

        @Test
        void normalEventsNeverAskForReconciliation() {
            assertFalse(after(ACK, fill("f1", 40), CANCEL_REQUEST, CANCELLED_BY_BROKER)
                    .order()
                    .needsReconciliation());
        }
    }

    @Nested
    @DisplayName("6. What is safe to do next")
    class NextAction {

        @Test
        void waitWhileMoreEventsAreExpected() {
            assertAll(
                    () -> assertEquals(SafeAction.WAIT, machine.nextAction(newOrder())),
                    () -> assertEquals(SafeAction.WAIT, machine.nextAction(after(ACK).order())),
                    () -> assertEquals(SafeAction.WAIT, machine.nextAction(after(fill("f1", 40)).order())),
                    () -> assertEquals(SafeAction.WAIT, machine.nextAction(after(ACK, CANCEL_REQUEST).order())));
        }

        @Test
        void nothingIsLeftToDoWhenTheOrderIsFinished() {
            assertAll(
                    () -> assertEquals(SafeAction.NONE, machine.nextAction(after(REJECT).order())),
                    () -> assertEquals(SafeAction.NONE, machine.nextAction(after(fill("f1", 100)).order())),
                    () -> assertEquals(
                            SafeAction.NONE,
                            machine.nextAction(after(ACK, CANCEL_REQUEST, CANCELLED_BY_BROKER).order())));
        }

        @Test
        void anUnknownOrderMustBeReconciled() {
            assertEquals(SafeAction.RECONCILE, machine.nextAction(after(TIMEOUT).order()));
        }

        @Test
        void aConflictMustBeReconciledEvenWhenTheOrderLooksFinished() {
            Order order = after(ACK, fill("f1", 100), fill("f2", 10)).order();
            assertEquals(FILLED, order.status());
            assertEquals(SafeAction.RECONCILE, machine.nextAction(order));
        }
    }

    private static Order newOrder() {
        return Order.submitted("order-1", 100);
    }

    private static Filled fill(String eventId, long quantity) {
        return new Filled(eventId, quantity);
    }

    /** Applies the events to a new order of 100 and returns the last transition. */
    private Transition after(OrderEvent... events) {
        Transition last = null;
        Order order = newOrder();
        for (OrderEvent event : events) {
            last = machine.apply(order, event);
            order = last.order();
        }
        return last;
    }

    private static void assertResult(
            Transition actual, Transition.Outcome outcome, OrderStatus status, long filledQuantity) {
        assertAll(
                () -> assertEquals(outcome, actual.outcome(), "outcome"),
                () -> assertEquals(status, actual.order().status(), "status"),
                () -> assertEquals(filledQuantity, actual.order().filledQuantity(), "filled quantity"));
    }
}
