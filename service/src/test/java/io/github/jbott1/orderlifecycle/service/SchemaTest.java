package io.github.jbott1.orderlifecycle.service;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.simple.JdbcClient;

/** The tables refuse impossible data by themselves. These tests pass from the start. */
@DatabaseTest
class SchemaTest {

    @Autowired
    JdbcClient jdbc;

    final String id = UUID.randomUUID().toString();

    @BeforeEach
    void anOrderWithOneEvent() {
        run("INSERT INTO orders (order_id, quantity, status) VALUES (:id, 100, 'ACCEPTED')");
        run("INSERT INTO order_events (order_id, event_id, sequence, event_type, outcome)"
                + " VALUES (:id, 'ack', 1, 'ACKNOWLEDGED', 'APPLIED')");
    }

    @Test
    void anOrdinaryUpdateIsAccepted() {
        assertDoesNotThrow(() -> run("UPDATE orders SET filled_quantity = 100, status = 'FILLED' WHERE order_id = :id"));
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "UPDATE orders SET filled_quantity = 101 WHERE order_id = :id",
        "UPDATE orders SET status = 'FILLED', filled_quantity = 99 WHERE order_id = :id",
        "UPDATE orders SET status = 'LOST' WHERE order_id = :id",
        "UPDATE order_events SET outcome = 'STALE' WHERE order_id = :id",
        "DELETE FROM order_events WHERE order_id = :id",
        "INSERT INTO order_events (order_id, event_id, sequence, event_type, outcome)"
                + " VALUES (:id, 'ack', 2, 'ACKNOWLEDGED', 'STALE')",
        "INSERT INTO order_events (order_id, event_id, sequence, event_type, outcome)"
                + " VALUES (:id, 'other', 1, 'CANCELLED', 'APPLIED')",
        "INSERT INTO order_events (order_id, event_id, sequence, event_type, outcome)"
                + " VALUES (:id, 'fill', 2, 'FILLED', 'APPLIED')"
    })
    void impossibleDataIsRefused(String sql) {
        assertThrows(DataAccessException.class, () -> run(sql));
    }

    private void run(String sql) {
        jdbc.sql(sql).param("id", id).update();
    }
}
