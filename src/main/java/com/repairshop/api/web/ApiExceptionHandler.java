package com.repairshop.api.web;

import com.repairshop.api.dto.ApiError;
import com.repairshop.repository.DataAccessException;
import com.repairshop.service.AccessDeniedException;
import com.repairshop.service.BusinessRuleException;
import com.repairshop.service.OrderNotFoundException;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

/**
 * Turns the exceptions of the main module into HTTP answers with a JSON body:
 * <pre>
 * 400 Bad Request   - the request is malformed (missing field, not JSON, unknown status name)
 * 401 Unauthorized  - wrong password (missing/invalid token is answered by AuthInterceptor)
 * 403 Forbidden     - the user's role may not do this (AccessDeniedException)
 * 404 Not Found     - the order does not exist OR belongs to another organization/customer
 * 409 Conflict      - a business rule rejected the action (BusinessRuleException)
 * 500               - unexpected error; details only go to the server log, never to the client
 * </pre>
 */
@RestControllerAdvice
public class ApiExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(ApiExceptionHandler.class);

    @ExceptionHandler(BadRequestException.class)
    public ResponseEntity<ApiError> badRequest(BadRequestException e, HttpServletRequest request) {
        return answer(HttpStatus.BAD_REQUEST, e.getMessage(), request);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiError> unreadableBody(HttpMessageNotReadableException e, HttpServletRequest request) {
        return answer(HttpStatus.BAD_REQUEST,
                "The request body is missing or is not valid JSON (check field names and values, e.g. the status name).",
                request);
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ApiError> wrongParameter(MethodArgumentTypeMismatchException e, HttpServletRequest request) {
        return answer(HttpStatus.BAD_REQUEST, "\"" + e.getValue() + "\" is not a valid value for " + e.getName() + ".",
                request);
    }

    @ExceptionHandler(LoginFailedException.class)
    public ResponseEntity<ApiError> loginFailed(LoginFailedException e, HttpServletRequest request) {
        return answer(HttpStatus.UNAUTHORIZED, e.getMessage(), request);
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ApiError> forbidden(AccessDeniedException e, HttpServletRequest request) {
        return answer(HttpStatus.FORBIDDEN, e.getMessage(), request);
    }

    @ExceptionHandler(OrderNotFoundException.class)
    public ResponseEntity<ApiError> notFound(OrderNotFoundException e, HttpServletRequest request) {
        return answer(HttpStatus.NOT_FOUND, e.getMessage(), request);
    }

    @ExceptionHandler(BusinessRuleException.class)
    public ResponseEntity<ApiError> ruleBroken(BusinessRuleException e, HttpServletRequest request) {
        return answer(HttpStatus.CONFLICT, e.getMessage(), request);
    }

    @ExceptionHandler(DataAccessException.class)
    public ResponseEntity<ApiError> databaseError(DataAccessException e, HttpServletRequest request) {
        log.error("Database error on {}", request.getRequestURI(), e);
        return answer(HttpStatus.INTERNAL_SERVER_ERROR, "A database error occurred. Nothing was changed.", request);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiError> unexpected(Exception e, HttpServletRequest request) {
        // Spring's own errors (unknown address 404, wrong HTTP method 405, ...) keep their status.
        if (e instanceof ErrorResponse springError) {
            HttpStatus status = HttpStatus.resolve(springError.getStatusCode().value());
            if (status != null && status.is4xxClientError()) {
                return answer(status, e.getMessage(), request);
            }
        }
        log.error("Unexpected error on {}", request.getRequestURI(), e);
        return answer(HttpStatus.INTERNAL_SERVER_ERROR, "An unexpected error occurred.", request);
    }

    private static ResponseEntity<ApiError> answer(HttpStatus status, String message, HttpServletRequest request) {
        return ResponseEntity.status(status).body(ApiError.of(status, message, request.getRequestURI()));
    }
}
