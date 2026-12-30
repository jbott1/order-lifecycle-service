package io.github.jbott1.orderlifecycle.service;

import io.github.jbott1.orderlifecycle.Transition;
import java.time.Instant;

/** One row of an order's history. */
public record HistoryEntry(
        long sequence,
        String eventId,
        String eventType,
        Long fillQuantity,
        String rejectReason,
        Transition.Outcome outcome,
        Instant receivedAt) {}
