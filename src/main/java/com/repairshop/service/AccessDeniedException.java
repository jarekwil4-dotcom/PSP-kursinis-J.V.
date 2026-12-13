package com.repairshop.service;

/** The user's role does not allow the requested action (e.g. a customer trying to change a status). */
public class AccessDeniedException extends RepairSystemException {

    public AccessDeniedException(String message) {
        super(message);
    }
}
