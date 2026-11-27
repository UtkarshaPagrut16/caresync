package com.caresync.exception;

/**
 * Thrown when a request clashes with existing data -> HTTP 409.
 * Examples: doctor already booked for that slot, email already registered.
 */
public class ConflictException extends RuntimeException {

    public ConflictException(String message) {
        super(message);
    }
}
