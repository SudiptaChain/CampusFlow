package com.campusflow.dao;

import com.campusflow.exception.DatabaseException;
import com.campusflow.model.Student;

import java.sql.Connection;
import java.util.List;
import java.util.Optional;

public interface StudentDao extends CrudDao<Student, Integer> {
    Student save(Connection conn, Student student) throws DatabaseException;

    void update(Connection conn, Student student) throws DatabaseException;

    Optional<Student> findByStudentCode(String studentCode) throws DatabaseException;

    Optional<Student> findByUserId(int userId) throws DatabaseException;

    Optional<Student> findByEmail(String email) throws DatabaseException;

    List<Student> search(String keyword) throws DatabaseException;

    List<Student> findByDepartmentAndSemester(Integer departmentId, Integer semester) throws DatabaseException;

    int getNextSequenceForDepartmentYear(int departmentId, int admissionYear) throws DatabaseException;

    long countAll() throws DatabaseException;
}
