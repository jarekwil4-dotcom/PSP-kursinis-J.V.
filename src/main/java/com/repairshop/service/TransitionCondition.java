package com.repairshop.service;

import java.util.Optional;

/** The condition attached to one allowed status transition. */
@FunctionalInterface
public interface TransitionCondition {

    /** @return the reason the transition is not allowed yet, or empty if all conditions are met */
    Optional<String> unmetReason(OrderFacts facts);
}
