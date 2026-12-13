package com.repairshop.repository;

import com.repairshop.model.RepairWork;

import java.util.List;

/**
 * Access to the repair work recorded on an order.
 * The service always checks that the user may access the order before calling these methods.
 */
public interface RepairWorkRepository {

    List<RepairWork> findByOrder(int orderId);

    RepairWork add(int orderId, String description);

    /** @return false if no work item with this id belongs to the order */
    boolean markDone(int orderId, int workId);
}
