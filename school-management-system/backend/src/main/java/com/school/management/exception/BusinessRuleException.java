package com.school.management.exception;

/**
 * Thrown when a request is valid but conflicts with the current state
 * (no copies left, bus full, fee already paid...) -> HTTP 409.
 */
public class BusinessRuleException extends RuntimeException {

    public BusinessRuleException(String message) {
        super(message);
    }
}
