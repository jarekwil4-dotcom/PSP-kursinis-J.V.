package com.repairshop.service;

/** Base class for every expected rejection. The message is safe to show to the user. */
public abstract class RepairSystemException extends RuntimeException {

    protected RepairSystemException(String message) {
        super(message);
    }
}
