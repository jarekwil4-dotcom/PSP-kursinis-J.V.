package com.repairshop.api.web;

import com.repairshop.api.RepairSystemProvider;
import com.repairshop.api.dto.Requests;
import com.repairshop.api.dto.Responses.OrderSummary;
import com.repairshop.api.dto.Responses.OrderView;
import com.repairshop.api.security.AuthInterceptor;
import com.repairshop.model.Fault;
import com.repairshop.model.Part;
import com.repairshop.model.User;
import com.repairshop.service.RepairOrderService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.function.Consumer;

/**
 * Employee actions on repair orders. Every method passes the logged-in user to RepairOrderService,
 * which checks the role ("only employees", else 403) and the organization ("not found", 404)
 * before doing anything. The controller itself contains no business rules.
 * Every change answers with the updated order.
 */
@RestController
@RequestMapping("/api")
public class OrderController {

    private final RepairSystemProvider system;

    public OrderController(RepairSystemProvider system) {
        this.system = system;
    }

    @GetMapping("/orders")
    public List<OrderSummary> listOrders(@RequestAttribute(AuthInterceptor.CURRENT_USER) User user) {
        return system.call(service -> service.listOrders(user).stream().map(OrderSummary::from).toList());
    }

    @GetMapping("/orders/{orderId}")
    public OrderView getOrder(@RequestAttribute(AuthInterceptor.CURRENT_USER) User user, @PathVariable("orderId") int orderId) {
        return system.call(service -> OrderView.from(service.getOrderDetails(user, orderId)));
    }

    @PutMapping("/orders/{orderId}/fault")
    public OrderView selectFault(@RequestAttribute(AuthInterceptor.CURRENT_USER) User user, @PathVariable("orderId") int orderId,
                                 @RequestBody Requests.SelectFault body) {
        int faultId = BadRequestException.require(body.faultId(), "faultId");
        return changeAndShow(user, orderId, service -> service.selectFault(user, orderId, faultId));
    }

    @PutMapping("/orders/{orderId}/part")
    public OrderView confirmPart(@RequestAttribute(AuthInterceptor.CURRENT_USER) User user, @PathVariable("orderId") int orderId,
                                 @RequestBody Requests.ConfirmPart body) {
        int partId = BadRequestException.require(body.partId(), "partId");
        return changeAndShow(user, orderId, service -> service.confirmPart(user, orderId, partId));
    }

    @PostMapping("/orders/{orderId}/works")
    public OrderView addWork(@RequestAttribute(AuthInterceptor.CURRENT_USER) User user, @PathVariable("orderId") int orderId,
                             @RequestBody Requests.AddWork body) {
        String description = BadRequestException.require(body.description(), "description");
        return changeAndShow(user, orderId, service -> service.addRepairWork(user, orderId, description));
    }

    @PostMapping("/orders/{orderId}/works/{workId}/done")
    public OrderView markWorkDone(@RequestAttribute(AuthInterceptor.CURRENT_USER) User user, @PathVariable("orderId") int orderId,
                                  @PathVariable("workId") int workId) {
        return changeAndShow(user, orderId, service -> service.markWorkDone(user, orderId, workId));
    }

    @PutMapping("/orders/{orderId}/inspection")
    public OrderView recordInspection(@RequestAttribute(AuthInterceptor.CURRENT_USER) User user, @PathVariable("orderId") int orderId,
                                      @RequestBody Requests.Inspection body) {
        boolean passed = BadRequestException.require(body.passed(), "passed");
        return changeAndShow(user, orderId, service -> service.recordFinalInspection(user, orderId, passed));
    }

    @PutMapping("/orders/{orderId}/status")
    public OrderView changeStatus(@RequestAttribute(AuthInterceptor.CURRENT_USER) User user, @PathVariable("orderId") int orderId,
                                  @RequestBody Requests.ChangeStatus body) {
        var status = BadRequestException.require(body.status(), "status");
        return changeAndShow(user, orderId, service -> service.changeStatus(user, orderId, status));
    }

    @PostMapping("/orders/{orderId}/publish")
    public OrderView publish(@RequestAttribute(AuthInterceptor.CURRENT_USER) User user, @PathVariable("orderId") int orderId,
                             @RequestBody Requests.Publish body) {
        String note = BadRequestException.require(body.note(), "note");
        return changeAndShow(user, orderId, service -> service.publishForCustomer(user, orderId, note));
    }

    @GetMapping("/faults")
    public List<Fault> faultCatalog() {
        return system.call(RepairOrderService::faultCatalog);
    }

    @GetMapping("/parts")
    public List<Part> partCatalog(@RequestAttribute(AuthInterceptor.CURRENT_USER) User user) {
        return system.call(service -> service.partCatalog(user));
    }

    /** Runs the change and then reads the order again, in the same request (same connection). */
    private OrderView changeAndShow(User user, int orderId, Consumer<RepairOrderService> change) {
        return system.call(service -> {
            change.accept(service);
            return OrderView.from(service.getOrderDetails(user, orderId));
        });
    }
}
