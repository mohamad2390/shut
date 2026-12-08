package com.shut.auth;

/** Two profiles cannot be joined automatically because both hold data that would collide. */
public class AccountMergeConflictException extends RuntimeException {

    public AccountMergeConflictException(String message, Throwable cause) {
        super(message, cause);
    }
}
