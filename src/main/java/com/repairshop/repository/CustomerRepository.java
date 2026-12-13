package com.repairshop.repository;

import com.repairshop.model.Computer;
import com.repairshop.model.Customer;

import java.util.Optional;

/** Access to customers and their computers, always within one organization. */
public interface CustomerRepository {

    Optional<Customer> findCustomer(int organizationId, int customerId);

    Optional<Computer> findComputer(int organizationId, int computerId);
}
