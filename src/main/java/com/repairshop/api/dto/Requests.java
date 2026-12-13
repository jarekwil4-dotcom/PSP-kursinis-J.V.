package com.repairshop.api.dto;

import com.repairshop.model.OrderStatus;

/**
 * JSON bodies the client sends. Wrapper types (Integer, Boolean) are used on purpose:
 * a missing field arrives as null and is answered with 400 instead of silently becoming 0 or false.
 * <p>
 * None of them contains an organization id: the organization always comes from the login.
 * If a client adds one anyway (e.g. "organizationId": 2), it is simply ignored.
 */
public final class Requests {

    private Requests() {
    }

    public record Login(String username, String password) {
    }

    public record SelectFault(Integer faultId) {
    }

    public record ConfirmPart(Integer partId) {
    }

    public record AddWork(String description) {
    }

    public record Inspection(Boolean passed) {
    }

    public record ChangeStatus(OrderStatus status) {
    }

    public record Publish(String note) {
    }

    public record UpdateSettings(Boolean finalInspectionRequired) {
    }
}
