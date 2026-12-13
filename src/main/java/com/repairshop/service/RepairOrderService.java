package com.repairshop.service;

import com.repairshop.model.Computer;
import com.repairshop.model.Customer;
import com.repairshop.model.CustomerOrderView;
import com.repairshop.model.Fault;
import com.repairshop.model.OrderDetails;
import com.repairshop.model.OrderStatus;
import com.repairshop.model.OrganizationSettings;
import com.repairshop.model.Part;
import com.repairshop.model.RepairOrder;
import com.repairshop.model.RepairWork;
import com.repairshop.model.User;
import com.repairshop.repository.CustomerRepository;
import com.repairshop.repository.FaultRepository;
import com.repairshop.repository.OrganizationSettingsRepository;
import com.repairshop.repository.OrderRepository;
import com.repairshop.repository.PartRepository;
import com.repairshop.repository.RepairWorkRepository;
import com.repairshop.repository.TransactionRunner;

import java.util.List;

/**
 * MAIN MODULE: "Repair Process and Decision Management".
 * <p>
 * Every public method follows the same pattern:
 * <ol>
 *   <li>load the order through {@link AccessGuard} (checks role and organization),</li>
 *   <li>check all business rules,</li>
 *   <li>only if everything passes, change and save the data.</li>
 * </ol>
 * If any check fails, an exception explains why and nothing is saved.
 * This class knows nothing about JavaFX or SQL.
 */
public class RepairOrderService {

    private final OrderRepository orders;
    private final PartRepository parts;
    private final FaultRepository faults;
    private final CustomerRepository customers;
    private final RepairWorkRepository works;
    private final TransactionRunner transactions;
    private final OrganizationSettingsRepository settings;
    private final AccessGuard accessGuard;
    private final StatusTransitionRules transitionRules;
    private final PartCompatibilityChecker compatibilityChecker;

    public RepairOrderService(OrderRepository orders, PartRepository parts, FaultRepository faults,
                              CustomerRepository customers, RepairWorkRepository works,
                              TransactionRunner transactions, OrganizationSettingsRepository settings,
                              StatusTransitionRules transitionRules, PartCompatibilityChecker compatibilityChecker) {
        this.orders = orders;
        this.parts = parts;
        this.faults = faults;
        this.customers = customers;
        this.works = works;
        this.transactions = transactions;
        this.settings = settings;
        this.transitionRules = transitionRules;
        this.compatibilityChecker = compatibilityChecker;
        this.accessGuard = new AccessGuard(orders);
    }

    // ------------------------------------------------------------------ Viewing (employee)

    public List<RepairOrder> listOrders(User employee) {
        accessGuard.requireEmployee(employee);
        return orders.findByOrganization(employee.organizationId());
    }

    public OrderDetails getOrderDetails(User employee, int orderId) {
        RepairOrder order = accessGuard.loadOrderForEmployee(employee, orderId);
        int orgId = order.getOrganizationId();
        Customer customer = customers.findCustomer(orgId, order.getCustomerId()).orElse(null);
        Computer computer = customers.findComputer(orgId, order.getComputerId()).orElse(null);
        Fault fault = order.getFaultId() == null ? null : faults.findById(order.getFaultId()).orElse(null);
        Part part = order.getPartId() == null ? null : parts.findById(orgId, order.getPartId()).orElse(null);
        return new OrderDetails(order, customer, computer, fault, part, works.findByOrder(orderId));
    }

    public List<Fault> faultCatalog() {
        return faults.findAll();
    }

    public List<Part> partCatalog(User employee) {
        accessGuard.requireEmployee(employee);
        return parts.findByOrganization(employee.organizationId());
    }

    // ------------------------------------------------------------------ Viewing (customer)

    public List<CustomerOrderView> listPublishedOrders(User customer) {
        accessGuard.requireCustomer(customer);
        return orders.findByCustomer(customer.organizationId(), customer.customerId()).stream()
                .filter(RepairOrder::isPublished)
                .map(this::toCustomerView)
                .toList();
    }

    public CustomerOrderView getPublishedOrder(User customer, int orderId) {
        return toCustomerView(accessGuard.loadOrderForCustomer(customer, orderId));
    }

    private CustomerOrderView toCustomerView(RepairOrder order) {
        String model = customers.findComputer(order.getOrganizationId(), order.getComputerId())
                .map(Computer::model).orElse("Unknown computer");
        return new CustomerOrderView(order.getId(), model, order.getStatus(), order.getPublishedNote());
    }

    // ------------------------------------------------------------------ Repair process (employee)

    /** Rule 1: only faults from the predefined catalog can be selected. */
    public void selectFault(User employee, int orderId, int faultId) {
        RepairOrder order = accessGuard.loadOrderForEmployee(employee, orderId);
        requireNotCompleted(order);
        if (order.isPartConfirmed()) {
            throw new BusinessRuleException("A part is already confirmed for this order, so the fault can no longer be changed.");
        }
        Fault fault = faults.findById(faultId)
                .orElseThrow(() -> new BusinessRuleException("Fault " + faultId + " is not in the fault catalog."));

        order.setFaultId(fault.id());
        orders.update(order);
    }

    /**
     * Rule 2: a part is confirmed only if it matches the fault, is compatible with the
     * computer and is in stock. On success one unit is taken out of stock; the order
     * status is NOT changed.
     */
    public Part confirmPart(User employee, int orderId, int partId) {
        RepairOrder order = accessGuard.loadOrderForEmployee(employee, orderId);
        requireNotCompleted(order);
        if (order.isPartConfirmed()) {
            throw new BusinessRuleException("A part has already been confirmed for order " + orderId + ".");
        }
        if (order.getFaultId() == null) {
            throw new BusinessRuleException("Select a fault before selecting a part.");
        }
        Fault fault = faults.findById(order.getFaultId())
                .orElseThrow(() -> new BusinessRuleException("The order's fault is not in the catalog."));
        Part part = parts.findById(order.getOrganizationId(), partId)
                .orElseThrow(() -> new BusinessRuleException("Part " + partId + " is not in your parts catalog."));
        Computer computer = customers.findComputer(order.getOrganizationId(), order.getComputerId())
                .orElseThrow(() -> new BusinessRuleException("The order's computer was not found."));

        if (fault.requiresPart() && part.category() != fault.requiredPartCategory()) {
            throw new BusinessRuleException("The fault \"" + fault.name() + "\" needs a "
                    + fault.requiredPartCategory() + " part, but \"" + part.name() + "\" is a " + part.category() + " part.");
        }
        compatibilityChecker.findIncompatibility(part, computer).ifPresent(reason -> {
            throw new BusinessRuleException(reason);
        });
        if (part.stock() < 1) {
            throw new BusinessRuleException(shortageMessage(part));
        }

        // Reserve stock and save the order together, so they can never get out of sync.
        return transactions.inTransaction(() -> {
            if (!parts.reserveOne(order.getOrganizationId(), part.id())) {
                throw new BusinessRuleException(shortageMessage(part));
            }
            order.setPartId(part.id());
            orders.update(order);
            return part;
        });
    }

    private String shortageMessage(Part part) {
        return "Not enough stock: \"" + part.name() + "\" has " + part.stock()
                + " unit(s) left. The order can be moved to \"" + OrderStatus.AWAITING_PARTS + "\".";
    }

    public RepairWork addRepairWork(User employee, int orderId, String description) {
        RepairOrder order = accessGuard.loadOrderForEmployee(employee, orderId);
        requireNotCompleted(order);
        if (description == null || description.isBlank()) {
            throw new BusinessRuleException("The repair work description cannot be empty.");
        }
        return works.add(order.getId(), description.trim());
    }

    public void markWorkDone(User employee, int orderId, int workId) {
        RepairOrder order = accessGuard.loadOrderForEmployee(employee, orderId);
        requireNotCompleted(order);
        if (!works.markDone(order.getId(), workId)) {
            throw new BusinessRuleException("Repair work " + workId + " does not belong to order " + orderId + ".");
        }
    }

    public void recordFinalInspection(User employee, int orderId, boolean passed) {
        RepairOrder order = accessGuard.loadOrderForEmployee(employee, orderId);
        if (order.getStatus() != OrderStatus.UNDER_REPAIR) {
            throw new BusinessRuleException("The final inspection can only be recorded while the order is \""
                    + OrderStatus.UNDER_REPAIR + "\".");
        }
        order.setFinalInspectionPassed(passed);
        orders.update(order);
    }

    /**
     * Rule 3: the status only changes when an employee asks for it and the transition's conditions are met.
     * Phase III: the rules also use the settings of the order's organization (tenant), loaded fresh
     * from the database for every call, so each organization gets its own behaviour.
     */
    public void changeStatus(User employee, int orderId, OrderStatus newStatus) {
        RepairOrder order = accessGuard.loadOrderForEmployee(employee, orderId);
        Fault fault = order.getFaultId() == null ? null : faults.findById(order.getFaultId()).orElse(null);
        OrganizationSettings organizationSettings = settings.find(order.getOrganizationId());
        OrderFacts facts = new OrderFacts(fault, order.isPartConfirmed(),
                works.findByOrder(order.getId()), order.getFinalInspectionPassed(),
                organizationSettings.finalInspectionRequired());

        transitionRules.check(order.getStatus(), newStatus, facts); // throws if not allowed

        order.setStatus(newStatus);
        orders.update(order);
    }

    /** Makes information visible to the customer who owns this order (and only to them). */
    public void publishForCustomer(User employee, int orderId, String note) {
        RepairOrder order = accessGuard.loadOrderForEmployee(employee, orderId);
        if (note == null || note.isBlank()) {
            throw new BusinessRuleException("The published information cannot be empty.");
        }
        order.setPublishedNote(note.trim());
        orders.update(order);
    }

    // ------------------------------------------------------------------ Organization settings (Phase III)

    /** The settings of the user's own organization. */
    public OrganizationSettings getSettings(User employee) {
        accessGuard.requireEmployee(employee);
        return settings.find(employee.organizationId());
    }

    /**
     * Changes a setting of the employee's OWN organization. The organization id always comes from
     * the logged-in user, never from the request, so one tenant cannot change another tenant's settings.
     */
    public OrganizationSettings updateSettings(User employee, boolean finalInspectionRequired) {
        accessGuard.requireEmployee(employee);
        OrganizationSettings updated = new OrganizationSettings(employee.organizationId(), finalInspectionRequired);
        settings.save(updated);
        return updated;
    }

    private void requireNotCompleted(RepairOrder order) {
        if (order.getStatus() == OrderStatus.COMPLETED) {
            throw new BusinessRuleException("Order " + order.getId() + " is completed and can no longer be changed.");
        }
    }
}
