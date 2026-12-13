package com.repairshop.api.web;

import com.repairshop.api.RepairSystemProvider;
import com.repairshop.api.security.AuthInterceptor;
import com.repairshop.model.CustomerOrderView;
import com.repairshop.model.User;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** What a customer can see: only their own orders, and only the information published for them. */
@RestController
@RequestMapping("/api/my-orders")
public class CustomerController {

    private final RepairSystemProvider system;

    public CustomerController(RepairSystemProvider system) {
        this.system = system;
    }

    @GetMapping
    public List<CustomerOrderView> myOrders(@RequestAttribute(AuthInterceptor.CURRENT_USER) User user) {
        return system.call(service -> service.listPublishedOrders(user));
    }

    @GetMapping("/{orderId}")
    public CustomerOrderView myOrder(@RequestAttribute(AuthInterceptor.CURRENT_USER) User user, @PathVariable("orderId") int orderId) {
        return system.call(service -> service.getPublishedOrder(user, orderId));
    }
}
