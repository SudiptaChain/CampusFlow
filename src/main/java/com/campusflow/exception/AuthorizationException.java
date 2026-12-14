package com.campusflow.exception;

/**
 * Thrown when a user attempts an action outside their role permissions.
 */
public class AuthorizationException extends CampusFlowException {
    public AuthorizationException(String message) {
        super(message);
    }
}
