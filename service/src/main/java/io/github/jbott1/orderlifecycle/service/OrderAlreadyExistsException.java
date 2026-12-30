package io.github.jbott1.orderlifecycle.service;

public class OrderAlreadyExistsException extends RuntimeException {

    public OrderAlreadyExistsException(String orderId) {
        super("There is already an order " + orderId + ".");
    }
}
