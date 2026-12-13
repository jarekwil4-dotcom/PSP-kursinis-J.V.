package com.repairshop.service;

import com.repairshop.model.RepairOrder;
import com.repairshop.model.User;
import com.repairshop.repository.OrderRepository;

/**
 * All permission checks in one place.
 * <ul>
 *   <li>Orders are always looked up with the user's own organization id, so an order
 *       of another organization is simply never found.</li>
 *   <li>Only employees may manage orders.</li>
 *   <li>Customers may only see their own orders, and only once information has been published.</li>
 * </ul>
 */
public class AccessGuard {

    private final OrderRepository orders;

    public AccessGuard(OrderRepository orders) {
        this.orders = orders;
    }

    public void requireEmployee(User user) {
        if (!user.isEmployee()) {
            throw new AccessDeniedException("Only employees can manage repair orders.");
        }
    }

    public void requireCustomer(User user) {
        if (!user.isCustomer()) {
            throw new AccessDeniedException("This view is only for customers.");
        }
    }

    /** Loads an order an employee wants to view or change. */
    public RepairOrder loadOrderForEmployee(User user, int orderId) {
        requireEmployee(user);
        return orders.findById(user.organizationId(), orderId)
                .orElseThrow(() -> new OrderNotFoundException(orderId));
    }

    /** Loads an order a customer wants to view. Other customers' and unpublished orders are "not found". */
    public RepairOrder loadOrderForCustomer(User user, int orderId) {
        requireCustomer(user);
        return orders.findById(user.organizationId(), orderId)
                .filter(order -> user.customerId() != null && order.getCustomerId() == user.customerId())
                .filter(RepairOrder::isPublished)
                .orElseThrow(() -> new OrderNotFoundException(orderId));
    }
}
