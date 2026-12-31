package com.school.management.exception;

/** Thrown when a unique value (email, ISBN, admission number...) already exists -> HTTP 409. */
public class DuplicateResourceException extends RuntimeException {

    public DuplicateResourceException(String message) {
        super(message);
    }
}
