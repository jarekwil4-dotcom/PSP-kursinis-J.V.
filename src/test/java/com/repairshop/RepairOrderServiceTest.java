package com.repairshop;

import com.repairshop.model.OrderStatus;
import com.repairshop.model.RepairOrder;
import com.repairshop.model.RepairWork;
import com.repairshop.service.AccessDeniedException;
import com.repairshop.service.BusinessRuleException;
import com.repairshop.service.OrderNotFoundException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests for the main module (RepairOrderService), based on the Stage I test scenarios. */
class RepairOrderServiceTest extends ServiceTestBase {

    @Test
    @DisplayName("Normal case: order 101, compatible DDR4 RAM with 2 in stock is confirmed, status unchanged")
    void compatiblePartInStockIsConfirmed() {
        service.confirmPart(anna, 101, 1);

        RepairOrder order = order(anna, 101);
        assertEquals(1, order.getPartId());
        assertEquals(OrderStatus.AWAITING_REPAIR, order.getStatus());
        assertEquals(1, stockOf(anna, 1), "one unit should be reserved from stock");
    }

    @Test
    @DisplayName("Conflict case: order 102, required DDR5 RAM has 0 in stock, so it is rejected and nothing changes")
    void partOutOfStockIsRejected() {
        BusinessRuleException error = assertThrows(BusinessRuleException.class,
                () -> service.confirmPart(anna, 102, 2));

        assertTrue(error.getMessage().contains("Not enough stock"), error.getMessage());
        RepairOrder order = order(anna, 102);
        assertNull(order.getPartId());
        assertEquals(OrderStatus.AWAITING_REPAIR, order.getStatus());
        assertEquals(0, stockOf(anna, 2));
    }

    @Test
    @DisplayName("Conflict case: a part is out of stock, so order 102 may move to Awaiting Parts")
    void outOfStockOrderCanWaitForParts() {
        service.changeStatus(anna, 102, OrderStatus.AWAITING_PARTS);

        assertEquals(OrderStatus.AWAITING_PARTS, order(anna, 102).getStatus());
    }

    @Test
    @DisplayName("Error case: order 103 uses DDR4, a DDR5 module is rejected as incompatible and not saved")
    void incompatiblePartIsRejected() {
        BusinessRuleException error = assertThrows(BusinessRuleException.class,
                () -> service.confirmPart(anna, 103, 2));

        assertTrue(error.getMessage().contains("incompatible"), error.getMessage());
        assertTrue(error.getMessage().contains("DDR4"), error.getMessage());
        assertNull(order(anna, 103).getPartId());
    }

    @Test
    @DisplayName("Conflict case: order 104 has unfinished work, so Completed is rejected and Under Repair is kept")
    void unfinishedRepairCannotBeCompleted() {
        BusinessRuleException error = assertThrows(BusinessRuleException.class,
                () -> service.changeStatus(anna, 104, OrderStatus.COMPLETED));

        assertTrue(error.getMessage().contains("not finished"), error.getMessage());
        assertEquals(OrderStatus.UNDER_REPAIR, order(anna, 104).getStatus());
    }

    @Test
    @DisplayName("Error case: a transition that is not in the table (Awaiting Repair -> Completed) is rejected")
    void transitionNotInTableIsRejected() {
        BusinessRuleException error = assertThrows(BusinessRuleException.class,
                () -> service.changeStatus(anna, 101, OrderStatus.COMPLETED));

        assertTrue(error.getMessage().contains("not allowed"), error.getMessage());
        assertEquals(OrderStatus.AWAITING_REPAIR, order(anna, 101).getStatus());
    }

    @Test
    @DisplayName("Error case: changing the status of nonexistent order 999 is rejected")
    void nonexistentOrderIsRejected() {
        OrderNotFoundException error = assertThrows(OrderNotFoundException.class,
                () -> service.changeStatus(anna, 999, OrderStatus.UNDER_REPAIR));

        assertEquals("Order 999 was not found.", error.getMessage());
    }

    @Test
    @DisplayName("Error case: a fault that is not in the catalog cannot be selected")
    void unknownFaultIsRejected() {
        assertThrows(BusinessRuleException.class, () -> service.selectFault(anna, 101, 99));

        assertEquals(1, order(anna, 101).getFaultId());
    }

    @Test
    @DisplayName("Permissions: customer 1 cannot change the status of their own order 101")
    void customerCannotChangeStatus() {
        assertThrows(AccessDeniedException.class,
                () -> service.changeStatus(john, 101, OrderStatus.UNDER_REPAIR));

        assertEquals(OrderStatus.AWAITING_REPAIR, order(anna, 101).getStatus());
    }

    @Test
    @DisplayName("Full scenario: order 101 goes from Awaiting Repair to Completed only after inspection passes")
    void fullRepairScenario() {
        service.confirmPart(anna, 101, 1);
        service.changeStatus(anna, 101, OrderStatus.UNDER_REPAIR);
        RepairWork work = service.addRepairWork(anna, 101, "Replace RAM module");
        service.markWorkDone(anna, 101, work.id());

        // The RAM fault requires a final inspection, so completing without one is rejected.
        BusinessRuleException error = assertThrows(BusinessRuleException.class,
                () -> service.changeStatus(anna, 101, OrderStatus.COMPLETED));
        assertTrue(error.getMessage().contains("final inspection"), error.getMessage());

        service.recordFinalInspection(anna, 101, true);
        service.changeStatus(anna, 101, OrderStatus.COMPLETED);

        assertEquals(OrderStatus.COMPLETED, order(anna, 101).getStatus());
    }
}
