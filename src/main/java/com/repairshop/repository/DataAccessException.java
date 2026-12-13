package com.repairshop.repository;

/** Thrown when the database cannot be read or written (a technical error, not a business rule). */
public class DataAccessException extends RuntimeException {

    public DataAccessException(String message, Throwable cause) {
        super(message, cause);
    }
}
