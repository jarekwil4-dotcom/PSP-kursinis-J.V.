package com.repairshop.model;

/**
 * A customer's computer and the specifications needed for compatibility checks.
 *
 * @param ramType          e.g. "DDR4" or "DDR5"
 * @param storageInterface e.g. "SATA" or "NVME"
 */
public record Computer(int id, int organizationId, int customerId, String model,
                       String ramType, String storageInterface) {
}
