package com.campusflow.dao;

import com.campusflow.exception.DatabaseException;
import com.campusflow.model.Course;

import java.util.List;
import java.util.Optional;

public interface CourseDao extends CrudDao<Course, Integer> {
    Optional<Course> findByCourseCode(String courseCode) throws DatabaseException;

    List<Course> findByDepartment(int departmentId) throws DatabaseException;

    List<Course> findByFaculty(int facultyId) throws DatabaseException;

    List<Course> search(String keyword) throws DatabaseException;

    void assignFaculty(int courseId, Integer facultyId) throws DatabaseException;
}
