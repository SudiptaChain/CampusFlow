package com.campusflow.dao;

import com.campusflow.exception.DatabaseException;
import com.campusflow.model.Faculty;

import java.sql.Connection;
import java.util.List;
import java.util.Optional;

public interface FacultyDao extends CrudDao<Faculty, Integer> {
    Faculty save(Connection conn, Faculty faculty) throws DatabaseException;

    void update(Connection conn, Faculty faculty) throws DatabaseException;

    Optional<Faculty> findByFacultyCode(String facultyCode) throws DatabaseException;

    Optional<Faculty> findByUserId(int userId) throws DatabaseException;

    Optional<Faculty> findByEmail(String email) throws DatabaseException;

    List<Faculty> search(String keyword) throws DatabaseException;

    int getNextSequenceForDepartmentYear(int departmentId, int joiningYear) throws DatabaseException;

    long countAll() throws DatabaseException;
}
