package com.repairshop.api.web;

/** The request itself is wrong (a required field is missing). Answered with 400. */
public class BadRequestException extends RuntimeException {

    public BadRequestException(String message) {
        super(message);
    }

    /** Returns the value, or answers 400 if the client did not send this field. */
    public static <T> T require(T value, String fieldName) {
        if (value == null) {
            throw new BadRequestException("The field \"" + fieldName + "\" is required.");
        }
        return value;
    }
}
