package com.repairshop.service;

/** A repair process rule was not met, so the action was rejected and nothing was changed. */
public class BusinessRuleException extends RepairSystemException {

    public BusinessRuleException(String message) {
        super(message);
    }
}
