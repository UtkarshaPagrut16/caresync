package com.caresync.exception;

/** Wrong login details or missing authentication -> HTTP 401. */
public class UnauthorizedException extends RuntimeException {

    public UnauthorizedException(String message) {
        super(message);
    }
}
