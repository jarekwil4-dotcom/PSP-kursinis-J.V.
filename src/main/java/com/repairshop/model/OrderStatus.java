package com.repairshop.model;

/** The four repair order statuses defined in the Stage I design. */
public enum OrderStatus {
    AWAITING_REPAIR("Awaiting Repair"),
    UNDER_REPAIR("Under Repair"),
    AWAITING_PARTS("Awaiting Parts"),
    COMPLETED("Completed");

    private final String displayName;

    OrderStatus(String displayName) {
        this.displayName = displayName;
    }

    public String displayName() {
        return displayName;
    }

    @Override
    public String toString() {
        return displayName;
    }
}
