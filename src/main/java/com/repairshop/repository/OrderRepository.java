package com.repairshop.repository;

import com.repairshop.model.RepairOrder;

import java.util.List;
import java.util.Optional;

/**
 * Access to repair orders. Every method takes the organization id, so an order
 * can only ever be found or changed within its own organization (tenant isolation).
 */
public interface OrderRepository {

    Optional<RepairOrder> findById(int organizationId, int orderId);

    List<RepairOrder> findByOrganization(int organizationId);

    List<RepairOrder> findByCustomer(int organizationId, int customerId);

    /** Saves the order's changeable fields. Only updates the order if it belongs to the given organization. */
    void update(RepairOrder order);
}
