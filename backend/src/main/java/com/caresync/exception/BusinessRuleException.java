package com.caresync.exception;

/**
 * Thrown when a request is well-formed but breaks a clinic rule -> HTTP 400.
 * Examples: booking with an inactive doctor, booking a date in the past,
 * booking outside the doctor's working hours.
 */
public class BusinessRuleException extends RuntimeException {

    public BusinessRuleException(String message) {
        super(message);
    }
}
