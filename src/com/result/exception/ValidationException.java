package com.result.exception;

/**
 * Signals input that breaks a rule. Its message is written for the user and shown as it is.
 */
public final class ValidationException extends Exception {

    private static final long serialVersionUID = 1L;

    public ValidationException(String message) {
        super(message);
    }
}
