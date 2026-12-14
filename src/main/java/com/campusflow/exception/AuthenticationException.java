package com.campusflow.exception;

/**
 * Thrown when login credentials are invalid or an account is inactive.
 */
public class AuthenticationException extends CampusFlowException {
    public AuthenticationException(String message) {
        super(message);
    }
}
