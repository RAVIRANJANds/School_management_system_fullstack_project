package com.school.management.exception;

/** Thrown when a refresh token / credential is missing, invalid or expired -> HTTP 401. */
public class UnauthorizedException extends RuntimeException {

    public UnauthorizedException(String message) {
        super(message);
    }
}
