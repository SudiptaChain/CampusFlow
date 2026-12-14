package com.campusflow.exception;

/**
 * Thrown when creating or updating a record would violate a uniqueness constraint.
 */
public class DuplicateRecordException extends CampusFlowException {
    public DuplicateRecordException(String message) {
        super(message);
    }
}
