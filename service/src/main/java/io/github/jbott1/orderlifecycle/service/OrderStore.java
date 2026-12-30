package io.github.jbott1.orderlifecycle.service;

import io.github.jbott1.orderlifecycle.Order;
import io.github.jbott1.orderlifecycle.OrderEvent;
import io.github.jbott1.orderlifecycle.OrderStateMachine;
import io.github.jbott1.orderlifecycle.Transition;
import java.util.List;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Saves orders and their events in PostgreSQL.
 *
 * <p>The state machine decides what an event means. This class only makes sure the answer is saved exactly once.
 */
@Repository
public class OrderStore {

    private final JdbcClient jdbc;
    private final TransactionTemplate transaction;
    private final OrderStateMachine machine = new OrderStateMachine();

    public OrderStore(JdbcClient jdbc, TransactionTemplate transaction) {
        this.jdbc = jdbc;
        this.transaction = transaction;
    }

    /**
     * Saves a new order that was just sent to the broker.
     *
     * @throws OrderAlreadyExistsException if the ID is taken. The existing order is not changed
     */
    public Order submit(String orderId, long quantity) {
        throw new UnsupportedOperationException("Not written yet. Start with service/guide.md, step 1.");
    }

    /**
     * Reads one order. {@link Order#seenEventIds()} is empty, because loading every ID would get slower forever.
     *
     * @throws OrderNotFoundException if there is no such order
     */
    public Order find(String orderId) {
        throw new UnsupportedOperationException("Not written yet. See service/guide.md, step 1.");
    }

    /**
     * Applies one event, and saves the order and the event together or not at all.
     *
     * @throws OrderNotFoundException if there is no such order
     * @throws OrderBusyException if other updates kept getting there first
     */
    public Transition record(String orderId, OrderEvent event) {
        throw new UnsupportedOperationException("Not written yet. See service/guide.md, steps 2 to 4.");
    }

    /**
     * Every event that was recorded for an order, oldest first.
     *
     * @throws OrderNotFoundException if there is no such order
     */
    public List<HistoryEntry> history(String orderId) {
        throw new UnsupportedOperationException("Not written yet. See service/guide.md, step 2.");
    }
}
