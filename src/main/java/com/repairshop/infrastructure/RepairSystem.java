package com.repairshop.infrastructure;

import com.repairshop.repository.UserRepository;
import com.repairshop.service.PartCompatibilityChecker;
import com.repairshop.service.RepairOrderService;
import com.repairshop.service.StatusTransitionRules;

/**
 * The main module (RepairOrderService) together with the user repository, connected to one database.
 * <p>
 * This is the only place where the objects are created and connected, so the desktop program,
 * the REST API and the tests all build the system in exactly the same way.
 */
public record RepairSystem(RepairOrderService service, UserRepository users) {

    public static RepairSystem create(Database database) {
        RepairOrderService service = new RepairOrderService(
                new JdbcOrderRepository(database),
                new JdbcPartRepository(database),
                new JdbcFaultRepository(database),
                new JdbcCustomerRepository(database),
                new JdbcRepairWorkRepository(database),
                new JdbcTransactionRunner(database),
                new JdbcOrganizationSettingsRepository(database),
                new StatusTransitionRules(),
                new PartCompatibilityChecker());
        return new RepairSystem(service, new JdbcUserRepository(database));
    }
}
