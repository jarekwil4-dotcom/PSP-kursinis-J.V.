package com.repairshop.model;

/**
 * Settings that each organization (tenant) chooses for itself.
 * They change how the repair rules behave for that organization only.
 *
 * @param finalInspectionRequired if true, EVERY order of this organization needs a passed
 *                                final inspection before it can be completed (not only orders
 *                                whose fault requires one)
 */
public record OrganizationSettings(int organizationId, boolean finalInspectionRequired) {
}
