package com.campusflow.exception;

/**
 * Base checked exception for all CampusFlow domain, validation, security, and persistence errors.
 */
public class CampusFlowException extends Exception {
    public CampusFlowException(String message) {
        super(message);
    }

    public CampusFlowException(String message, Throwable cause) {
        super(message, cause);
    }
}
