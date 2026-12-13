package com.repairshop.model;

/** One planned piece of repair work on an order, and whether it has been done. */
public record RepairWork(int id, int orderId, String description, boolean done) {

    @Override
    public String toString() {
        return (done ? "[done] " : "[todo] ") + description;
    }
}
