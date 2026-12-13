package com.repairshop.model;

/**
 * A logged-in user. Every user belongs to exactly one organization.
 * customerId is set only for customers (it links the user to their customer record).
 */
public record User(int id, int organizationId, String name, Role role, Integer customerId) {

    public boolean isEmployee() {
        return role == Role.EMPLOYEE;
    }

    public boolean isCustomer() {
        return role == Role.CUSTOMER;
    }

    @Override
    public String toString() {
        return name;
    }
}
