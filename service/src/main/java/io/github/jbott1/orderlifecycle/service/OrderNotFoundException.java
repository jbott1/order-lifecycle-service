package io.github.jbott1.orderlifecycle.service;

public class OrderNotFoundException extends RuntimeException {

    public OrderNotFoundException(String orderId) {
        super("There is no order " + orderId + ".");
    }
}
