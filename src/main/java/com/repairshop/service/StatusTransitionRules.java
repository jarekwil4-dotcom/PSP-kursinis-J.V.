package com.repairshop.service;

import com.repairshop.model.OrderStatus;

import java.util.EnumMap;
import java.util.Map;
import java.util.Optional;

import static com.repairshop.model.OrderStatus.AWAITING_PARTS;
import static com.repairshop.model.OrderStatus.AWAITING_REPAIR;
import static com.repairshop.model.OrderStatus.COMPLETED;
import static com.repairshop.model.OrderStatus.UNDER_REPAIR;

/**
 * The status transition table from the Stage I design.
 * <p>
 * Each allowed transition (from -> to) has one condition. Any transition that is not
 * in the table is rejected. To add or change a rule, only this table needs to change;
 * the service code stays the same.
 */
public class StatusTransitionRules {

    private final Map<OrderStatus, Map<OrderStatus, TransitionCondition>> allowed = new EnumMap<>(OrderStatus.class);

    public StatusTransitionRules() {
        allow(AWAITING_REPAIR, UNDER_REPAIR, StatusTransitionRules::canStartRepair);
        allow(AWAITING_REPAIR, AWAITING_PARTS, StatusTransitionRules::requiredPartMissing);
        allow(UNDER_REPAIR, AWAITING_PARTS, StatusTransitionRules::requiredPartMissing);
        allow(AWAITING_PARTS, UNDER_REPAIR, StatusTransitionRules::requiredPartNowAvailable);
        allow(UNDER_REPAIR, COMPLETED, StatusTransitionRules::canComplete);
    }

    private void allow(OrderStatus from, OrderStatus to, TransitionCondition condition) {
        allowed.computeIfAbsent(from, key -> new EnumMap<>(OrderStatus.class)).put(to, condition);
    }

    /**
     * Checks a requested status change.
     *
     * @throws BusinessRuleException with an explanation if the change is not allowed
     */
    public void check(OrderStatus from, OrderStatus to, OrderFacts facts) {
        if (from == to) {
            throw new BusinessRuleException("The order already has the status \"" + to + "\".");
        }
        TransitionCondition condition = allowed.getOrDefault(from, Map.of()).get(to);
        if (condition == null) {
            throw new BusinessRuleException(
                    "Changing the status from \"" + from + "\" to \"" + to + "\" is not allowed.");
        }
        condition.unmetReason(facts).ifPresent(reason -> {
            throw new BusinessRuleException(
                    "Cannot change the status from \"" + from + "\" to \"" + to + "\": " + reason);
        });
    }

    // ---- Conditions for each allowed transition ----

    private static Optional<String> canStartRepair(OrderFacts facts) {
        if (!facts.hasFault()) {
            return Optional.of("no fault has been selected.");
        }
        if (facts.partRequired() && !facts.partConfirmed()) {
            return Optional.of("the required part has not been confirmed as compatible and in stock.");
        }
        return Optional.empty();
    }

    private static Optional<String> requiredPartMissing(OrderFacts facts) {
        if (!facts.hasFault()) {
            return Optional.of("no fault has been selected.");
        }
        if (!facts.partRequired()) {
            return Optional.of("the selected fault does not require a replacement part.");
        }
        if (facts.partConfirmed()) {
            return Optional.of("the required part is already confirmed and in stock.");
        }
        return Optional.empty();
    }

    private static Optional<String> requiredPartNowAvailable(OrderFacts facts) {
        if (facts.partRequired() && !facts.partConfirmed()) {
            return Optional.of("the required part has not been confirmed as compatible and in stock yet.");
        }
        return Optional.empty();
    }

    private static Optional<String> canComplete(OrderFacts facts) {
        if (facts.works().isEmpty()) {
            return Optional.of("no repair work has been recorded.");
        }
        long unfinished = facts.unfinishedWorkCount();
        if (unfinished > 0) {
            return Optional.of(unfinished + " planned repair work item(s) are not finished.");
        }
        if (facts.finalInspectionRequired()) {
            if (facts.finalInspectionPassed() == null) {
                return Optional.of(facts.organizationRequiresInspection()
                        ? "your organization requires a final inspection for every order, and it has not been recorded."
                        : "the mandatory final inspection has not been recorded.");
            }
            if (!facts.finalInspectionPassed()) {
                return Optional.of("the mandatory final inspection failed.");
            }
        }
        return Optional.empty();
    }
}
