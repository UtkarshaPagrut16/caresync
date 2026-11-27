package com.caresync.exception;

/** Correct password, but the account is pending approval or disabled -> HTTP 403. */
public class AccountInactiveException extends RuntimeException {

    public AccountInactiveException(String message) {
        super(message);
    }
}
