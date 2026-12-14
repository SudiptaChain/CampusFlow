package com.campusflow.dao;

import com.campusflow.exception.DatabaseException;

import java.util.List;
import java.util.Optional;

/**
 * Generic repository contract demonstrating abstraction and polymorphism across entities.
 */
public interface CrudDao<T, ID> {
    T save(T entity) throws DatabaseException;

    void update(T entity) throws DatabaseException;

    void deleteById(ID id) throws DatabaseException;

    Optional<T> findById(ID id) throws DatabaseException;

    List<T> findAll() throws DatabaseException;
}
