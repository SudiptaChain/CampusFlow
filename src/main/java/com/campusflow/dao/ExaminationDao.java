package com.campusflow.dao;

import com.campusflow.exception.DatabaseException;
import com.campusflow.model.Examination;

import java.util.List;
import java.util.Optional;

public interface ExaminationDao extends CrudDao<Examination, Integer> {
    Optional<Examination> findByNameCourseYear(String examName, int courseId, String academicYear) throws DatabaseException;

    List<Examination> findByCourse(int courseId) throws DatabaseException;
}
