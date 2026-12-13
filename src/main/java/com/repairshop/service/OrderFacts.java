package com.repairshop.service;

import com.repairshop.model.Fault;
import com.repairshop.model.RepairWork;

import java.util.List;

/**
 * The facts about an order that the status transition rules need.
 * Collected by the service so the rules themselves never touch the database.
 *
 * @param fault the selected fault, or null if none has been selected yet
 * @param organizationRequiresInspection the setting of the order's organization (tenant):
 *                                       if true, every order needs a passed final inspection
 */
public record OrderFacts(Fault fault, boolean partConfirmed, List<RepairWork> works, Boolean finalInspectionPassed,
                         boolean organizationRequiresInspection) {

    /**
     * Phase III: a final inspection is needed if the fault requires it (Phase II rule)
     * OR if the organization's own setting requires it for all orders.
     */
    public boolean finalInspectionRequired() {
        return organizationRequiresInspection || (fault != null && fault.finalInspectionRequired());
    }

    public boolean hasFault() {
        return fault != null;
    }

    public boolean partRequired() {
        return fault != null && fault.requiresPart();
    }

    public long unfinishedWorkCount() {
        return works.stream().filter(work -> !work.done()).count();
    }
}
