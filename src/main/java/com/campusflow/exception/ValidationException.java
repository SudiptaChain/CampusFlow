package com.campusflow.exception;

/**
 * Thrown when user or system input violates business or format validation rules.
 */
public class ValidationException extends CampusFlowException {
    public ValidationException(String message) {
        super(message);
    }
}
