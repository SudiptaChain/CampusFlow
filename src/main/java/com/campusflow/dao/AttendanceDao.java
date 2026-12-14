package com.campusflow.dao;

import com.campusflow.exception.DatabaseException;
import com.campusflow.model.Attendance;

import java.sql.Connection;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface AttendanceDao extends CrudDao<Attendance, Integer> {
    void upsertBatch(Connection conn, List<Attendance> records) throws DatabaseException;

    Optional<Attendance> findByStudentCourseDate(int studentId, int courseId, LocalDate date) throws DatabaseException;

    List<Attendance> findByStudent(int studentId) throws DatabaseException;

    List<Attendance> findByCourseAndDate(int courseId, LocalDate date) throws DatabaseException;

    List<Attendance> findByCourse(int courseId) throws DatabaseException;
}
