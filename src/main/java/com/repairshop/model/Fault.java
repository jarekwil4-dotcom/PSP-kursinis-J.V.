package com.repairshop.model;

/**
 * An entry in the predefined fault catalog.
 *
 * @param requiredPartCategory the type of part needed to fix the fault, or null if no part is needed
 * @param finalInspectionRequired whether the order needs a passed final inspection before completion
 */
public record Fault(int id, String name, PartCategory requiredPartCategory, boolean finalInspectionRequired) {

    public boolean requiresPart() {
        return requiredPartCategory != null;
    }

    @Override
    public String toString() {
        return name;
    }
}
