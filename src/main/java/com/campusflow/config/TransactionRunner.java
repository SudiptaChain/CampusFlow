package com.campusflow.config;

import com.campusflow.exception.CampusFlowException;

/**
 * Abstraction for executing multi-DAO operations atomically inside a transaction.
 */
@FunctionalInterface
public interface TransactionRunner {
    <T> T run(DatabaseConfig.TransactionCallback<T> callback) throws CampusFlowException;
}
