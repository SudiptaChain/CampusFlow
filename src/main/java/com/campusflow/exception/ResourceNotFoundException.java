package com.campusflow.exception;

/**
 * Thrown when a requested entity cannot be found.
 */
public class ResourceNotFoundException extends CampusFlowException {
    public ResourceNotFoundException(String message) {
        super(message);
    }
}
