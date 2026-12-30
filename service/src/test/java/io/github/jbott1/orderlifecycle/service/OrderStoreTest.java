package io.github.jbott1.orderlifecycle.service;

import static io.github.jbott1.orderlifecycle.OrderStatus.*;
import static io.github.jbott1.orderlifecycle.Transition.Outcome.*;
import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.jbott1.orderlifecycle.Order;
import io.github.jbott1.orderlifecycle.OrderEvent;
import io.github.jbott1.orderlifecycle.OrderStatus;
import io.github.jbott1.orderlifecycle.Transition;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.stream.IntStream;
import java.util.stream.LongStream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.simple.JdbcClient;

@DatabaseTest
class OrderStoreTest {

    @Autowired
    OrderStore store;

    @Autowired
    JdbcClient jdbc;

    /** The tests share one database, so each one uses its own order. */
    final String id = UUID.randomUUID().toString();

    @Nested
    @DisplayName("1. Submit and find")
    class SubmitAndFind {

        @Test
        void aNewOrderCanBeFound() {
            assertEquals(Order.submitted(id, 100), store.submit(id, 100));
            assertEquals(Order.submitted(id, 100), store.find(id));
        }

        @Test
        void anUnknownOrderIsNotFound() {
            assertThrows(OrderNotFoundException.class, () -> store.find(id));
        }

        @Test
        void anIdCanBeUsedOnlyOnce() {
            store.submit(id, 100);
            assertThrows(OrderAlreadyExistsException.class, () -> store.submit(id, 5));
            assertEquals(100, store.find(id).quantity());
        }

        @Test
        void anImpossibleQuantityIsNotSaved() {
            assertThrows(IllegalArgumentException.class, () -> store.submit(id, 0));
            assertThrows(OrderNotFoundException.class, () -> store.find(id));
        }
    }

    @Nested
    @DisplayName("2. Record an event")
    class RecordAnEvent {

        @Test
        void theNewStateIsSaved() {
            store.submit(id, 100);
            store.record(id, new OrderEvent.Acknowledged("ack"));
            Transition result = store.record(id, fill("f1", 40));

            assertEquals(APPLIED, result.outcome());
            assertState(store.find(id), PARTIALLY_FILLED, 40);
            assertState(result.order(), PARTIALLY_FILLED, 40);
        }

        @Test
        void theHistoryListsEveryEventInOrder() {
            store.submit(id, 100);
            store.record(id, fill("f1", 40));
            store.record(id, new OrderEvent.Acknowledged("ack"));
            store.record(id, new OrderEvent.Rejected("no", "too late"));

            List<HistoryEntry> history = store.history(id);
            assertAll(
                    () -> assertEquals(List.of(1L, 2L, 3L), history.stream().map(HistoryEntry::sequence).toList()),
                    () -> assertEquals(List.of("f1", "ack", "no"), history.stream().map(HistoryEntry::eventId).toList()),
                    () -> assertEquals(
                            List.of(APPLIED, STALE, CONFLICT), history.stream().map(HistoryEntry::outcome).toList()),
                    () -> assertEquals(40, history.get(0).fillQuantity()),
                    () -> assertEquals("too late", history.get(2).rejectReason()));
            assertTrue(store.find(id).needsReconciliation());
        }

        @Test
        void anUnknownOrderIsNotFound() {
            assertThrows(OrderNotFoundException.class, () -> store.record(id, fill("f1", 1)));
            assertThrows(OrderNotFoundException.class, () -> store.history(id));
        }

        @Test
        void aNewOrderHasAnEmptyHistory() {
            store.submit(id, 100);
            assertEquals(List.of(), store.history(id));
        }
    }

    @Nested
    @DisplayName("3. Repeated events")
    class RepeatedEvents {

        @Test
        void aRepeatChangesNothing() {
            store.submit(id, 100);
            store.record(id, fill("f1", 40));

            assertEquals(DUPLICATE, store.record(id, fill("f1", 40)).outcome());
            assertState(store.find(id), PARTIALLY_FILLED, 40);
            assertEquals(1, store.history(id).size());
        }

        @Test
        void aRepeatedStaleEventIsADuplicate() {
            store.submit(id, 100);
            store.record(id, fill("f1", 40));
            store.record(id, new OrderEvent.Acknowledged("ack"));
            assertEquals(DUPLICATE, store.record(id, new OrderEvent.Acknowledged("ack")).outcome());
        }

        @Test
        void twoOrdersMayUseTheSameEventId() {
            String other = UUID.randomUUID().toString();
            store.submit(id, 100);
            store.submit(other, 100);
            store.record(id, fill("f1", 40));
            assertEquals(APPLIED, store.record(other, fill("f1", 40)).outcome());
        }
    }

    @Nested
    @DisplayName("4. Two updates at once")
    class TwoUpdatesAtOnce {

        @Test
        void noFillIsLost() throws Exception {
            int each = 150;
            store.submit(id, 1000);
            together(
                    () -> IntStream.range(0, each).forEach(n -> store.record(id, fill("a" + n, 1))),
                    () -> IntStream.range(0, each).forEach(n -> store.record(id, fill("b" + n, 1))));

            assertEquals(2 * each, store.find(id).filledQuantity());
            assertEquals(
                    LongStream.rangeClosed(1, 2 * each).boxed().toList(),
                    store.history(id).stream().map(HistoryEntry::sequence).toList());
        }

        @Test
        void theSameFillSentTwiceAtOnceCountsOnce() throws Exception {
            int fills = 100;
            store.submit(id, 1000);
            Runnable sendAll = () -> IntStream.range(0, fills).forEach(n -> store.record(id, fill("f" + n, 1)));
            together(sendAll, sendAll);

            assertEquals(fills, store.find(id).filledQuantity());
            assertEquals(fills, store.history(id).size());
        }

        @Test
        void theOrderIsNotChangedWhenItsEventCannotBeSaved() {
            store.submit(id, 100);
            // Takes the history's next sequence number, so that saving the event fails after the order was updated.
            jdbc.sql("INSERT INTO order_events (order_id, event_id, sequence, event_type, outcome)"
                            + " VALUES (:id, 'in the way', 1, 'ACKNOWLEDGED', 'APPLIED')")
                    .param("id", id)
                    .update();

            RuntimeException problem = assertThrows(RuntimeException.class, () -> store.record(id, fill("f1", 40)));

            assertTrue(problem instanceof OrderBusyException || problem instanceof DataAccessException);
            assertState(store.find(id), PENDING_SUBMIT, 0);
        }

        private void together(Runnable first, Runnable second) throws Exception {
            CyclicBarrier start = new CyclicBarrier(2);
            try (var threads = Executors.newFixedThreadPool(2)) {
                List<Callable<Void>> tasks = List.of(afterBarrier(start, first), afterBarrier(start, second));
                for (Future<Void> done : threads.invokeAll(tasks)) {
                    done.get();
                }
            }
        }

        private Callable<Void> afterBarrier(CyclicBarrier start, Runnable work) {
            return () -> {
                start.await();
                work.run();
                return null;
            };
        }
    }

    private static OrderEvent fill(String eventId, long quantity) {
        return new OrderEvent.Filled(eventId, quantity);
    }

    private static void assertState(Order order, OrderStatus status, long filled) {
        assertEquals(status, order.status());
        assertEquals(filled, order.filledQuantity());
    }
}
