package com.repairshop.model;

/** A customer of one repair company. */
public record Customer(int id, int organizationId, String name, String phone) {
}
