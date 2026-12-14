package com.campusflow.exception;

/**
 * Thrown when a JDBC or database connectivity operation fails.
 */
public class DatabaseException extends CampusFlowException {
    public DatabaseException(String message, Throwable cause) {
        super(message, cause);
    }

    public DatabaseException(String message) {
        super(message);
    }
}
