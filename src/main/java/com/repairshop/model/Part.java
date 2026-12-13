package com.repairshop.model;

/**
 * A spare part in one organization's catalog, with its stock level.
 *
 * @param spec the specification that must match the computer (e.g. "DDR4", "NVME"); null for GENERAL parts
 */
public record Part(int id, int organizationId, String name, PartCategory category, String spec, int stock) {

    @Override
    public String toString() {
        String specText = spec == null ? "" : ", " + spec;
        return name + " (" + category + specText + ", stock: " + stock + ")";
    }
}
