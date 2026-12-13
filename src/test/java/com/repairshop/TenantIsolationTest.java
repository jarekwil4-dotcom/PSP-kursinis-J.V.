package com.repairshop;

import com.repairshop.model.CustomerOrderView;
import com.repairshop.model.OrderStatus;
import com.repairshop.model.RepairOrder;
import com.repairshop.service.BusinessRuleException;
import com.repairshop.service.OrderNotFoundException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Client data isolation tests. FixIT Repairs (organization 1) and PC Doctor (organization 2)
 * must never be able to read or change each other's data, even when they know the record ids.
 */
class TenantIsolationTest extends ServiceTestBase {

    @Test
    @DisplayName("An employee of FixIT Repairs cannot read order 201 of PC Doctor")
    void employeeCannotReadOtherOrganizationsOrder() {
        assertThrows(OrderNotFoundException.class, () -> service.getOrderDetails(anna, 201));
    }

    @Test
    @DisplayName("An employee of FixIT Repairs cannot modify order 201 of PC Doctor, and nothing changes")
    void employeeCannotModifyOtherOrganizationsOrder() {
        assertThrows(OrderNotFoundException.class,
                () -> service.changeStatus(anna, 201, OrderStatus.UNDER_REPAIR));
        assertThrows(OrderNotFoundException.class,
                () -> service.publishForCustomer(anna, 201, "Changed by another company"));
        assertThrows(OrderNotFoundException.class,
                () -> service.addRepairWork(anna, 201, "Work added by another company"));
        assertThrows(OrderNotFoundException.class,
                () -> service.selectFault(anna, 201, 3));

        // PC Doctor's own employee sees the order exactly as it was.
        RepairOrder order = order(ben, 201);
        assertEquals(OrderStatus.AWAITING_REPAIR, order.getStatus());
        assertEquals("Your SSD has failed and will be replaced.", order.getPublishedNote());
        assertEquals(2, order.getFaultId());
        assertTrue(service.getOrderDetails(ben, 201).works().isEmpty());
    }

    @Test
    @DisplayName("An employee of FixIT Repairs cannot use a part from PC Doctor's stock")
    void employeeCannotUseOtherOrganizationsPart() {
        assertThrows(BusinessRuleException.class, () -> service.confirmPart(anna, 101, 6));

        assertNull(order(anna, 101).getPartId());
        assertEquals(4, stockOf(ben, 6));
    }

    @Test
    @DisplayName("Each organization's order list only contains its own orders")
    void orderListsOnlyContainOwnOrganization() {
        List<Integer> fixItOrders = service.listOrders(anna).stream().map(RepairOrder::getId).toList();
        List<Integer> pcDoctorOrders = service.listOrders(ben).stream().map(RepairOrder::getId).toList();

        assertEquals(List.of(101, 102, 103, 104, 105, 106), fixItOrders);
        assertEquals(List.of(201, 202), pcDoctorOrders);
    }

    @Test
    @DisplayName("Customer 1 cannot open order 201 (other company) or order 105 (other customer)")
    void customerCannotOpenOtherCustomersOrders() {
        assertThrows(OrderNotFoundException.class, () -> service.getPublishedOrder(john, 201));
        assertThrows(OrderNotFoundException.class, () -> service.getPublishedOrder(john, 105));

        List<Integer> visible = service.listPublishedOrders(john).stream().map(CustomerOrderView::orderId).toList();
        assertEquals(List.of(101), visible);
        assertEquals(List.of(105),
                service.listPublishedOrders(lukas).stream().map(CustomerOrderView::orderId).toList());
    }
}
