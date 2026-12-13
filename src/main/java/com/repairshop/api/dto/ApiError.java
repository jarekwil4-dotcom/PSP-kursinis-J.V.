package com.repairshop.api.dto;

import org.springframework.http.HttpStatus;

/** The JSON body of every error answer, e.g. {"status":403,"error":"Forbidden","message":"...","path":"/api/orders"}. */
public record ApiError(int status, String error, String message, String path) {

    public static ApiError of(HttpStatus status, String message, String path) {
        return new ApiError(status.value(), status.getReasonPhrase(), message, path);
    }
}
