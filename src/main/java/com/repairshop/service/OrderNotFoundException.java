package com.repairshop.service;

/**
 * The order does not exist, or it belongs to another organization or customer.
 * Both cases give the same message on purpose, so a user cannot even find out
 * whether another client's order exists.
 */
public class OrderNotFoundException extends RepairSystemException {

    public OrderNotFoundException(int orderId) {
        super("Order " + orderId + " was not found.");
    }
}
