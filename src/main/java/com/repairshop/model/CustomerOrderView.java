package com.repairshop.model;

/** The limited, read-only information a customer may see about their own published order. */
public record CustomerOrderView(int orderId, String computerModel, OrderStatus status, String publishedNote) {
}
