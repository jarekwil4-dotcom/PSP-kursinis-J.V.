package com.repairshop.model;

/**
 * A repair order. Belongs to one organization and one customer's computer.
 * <p>
 * partId is only set after a part has passed the compatibility and stock check
 * (that is what "part confirmed" means in this system).
 * finalInspectionPassed is null while no inspection has been recorded.
 * publishedNote is null until an employee publishes information for the customer.
 */
public class RepairOrder {

    private final int id;
    private final int organizationId;
    private final int customerId;
    private final int computerId;
    private Integer faultId;
    private Integer partId;
    private OrderStatus status;
    private Boolean finalInspectionPassed;
    private String publishedNote;

    public RepairOrder(int id, int organizationId, int customerId, int computerId, Integer faultId,
                       Integer partId, OrderStatus status, Boolean finalInspectionPassed, String publishedNote) {
        this.id = id;
        this.organizationId = organizationId;
        this.customerId = customerId;
        this.computerId = computerId;
        this.faultId = faultId;
        this.partId = partId;
        this.status = status;
        this.finalInspectionPassed = finalInspectionPassed;
        this.publishedNote = publishedNote;
    }

    public int getId() { return id; }
    public int getOrganizationId() { return organizationId; }
    public int getCustomerId() { return customerId; }
    public int getComputerId() { return computerId; }
    public Integer getFaultId() { return faultId; }
    public Integer getPartId() { return partId; }
    public OrderStatus getStatus() { return status; }
    public Boolean getFinalInspectionPassed() { return finalInspectionPassed; }
    public String getPublishedNote() { return publishedNote; }

    public boolean isPartConfirmed() {
        return partId != null;
    }

    public boolean isPublished() {
        return publishedNote != null;
    }

    public void setFaultId(Integer faultId) { this.faultId = faultId; }
    public void setPartId(Integer partId) { this.partId = partId; }
    public void setStatus(OrderStatus status) { this.status = status; }
    public void setFinalInspectionPassed(Boolean passed) { this.finalInspectionPassed = passed; }
    public void setPublishedNote(String publishedNote) { this.publishedNote = publishedNote; }
}
