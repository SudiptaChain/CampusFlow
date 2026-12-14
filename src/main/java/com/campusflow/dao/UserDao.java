package com.campusflow.dao;

import com.campusflow.exception.DatabaseException;
import com.campusflow.model.User;

import java.sql.Connection;
import java.util.Optional;

public interface UserDao extends CrudDao<User, Integer> {
    User save(Connection conn, User user) throws DatabaseException;

    void update(Connection conn, User user) throws DatabaseException;

    void deleteById(Connection conn, int userId) throws DatabaseException;

    Optional<User> findByUsername(String username) throws DatabaseException;

    Optional<User> findByEmail(String email) throws DatabaseException;

    void updateLastLogin(int userId) throws DatabaseException;

    void updatePasswordHash(int userId, String newHash) throws DatabaseException;

    void updateActiveStatus(int userId, boolean active) throws DatabaseException;

    long countAll() throws DatabaseException;
}
