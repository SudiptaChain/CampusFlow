package com.campusflow.dao;

import com.campusflow.exception.DatabaseException;
import com.campusflow.model.Enrollment;

import java.util.List;
import java.util.Optional;

public interface EnrollmentDao extends CrudDao<Enrollment, Integer> {
    Optional<Enrollment> findByStudentCourseYear(int studentId, int courseId, String academicYear) throws DatabaseException;

    List<Enrollment> findByCourse(int courseId) throws DatabaseException;

    List<Enrollment> findByStudent(int studentId) throws DatabaseException;
}
