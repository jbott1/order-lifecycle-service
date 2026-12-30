package io.github.jbott1.orderlifecycle.service;

public class OrderBusyException extends RuntimeException {

    public OrderBusyException(String orderId) {
        super("Too many updates at once to order " + orderId + ". Nothing was saved.");
    }
}
