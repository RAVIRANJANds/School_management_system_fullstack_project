package com.school.management.exception;

/** Thrown when input values are logically invalid (end before start, overpayment...) -> HTTP 400. */
public class BadRequestException extends RuntimeException {

    public BadRequestException(String message) {
        super(message);
    }
}
