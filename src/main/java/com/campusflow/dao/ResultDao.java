package com.campusflow.dao;

import com.campusflow.exception.DatabaseException;
import com.campusflow.model.Result;

import java.sql.Connection;
import java.util.List;
import java.util.Optional;

public interface ResultDao extends CrudDao<Result, Integer> {
    void upsertBatch(Connection conn, List<Result> results) throws DatabaseException;

    Optional<Result> findByExamAndStudent(int examId, int studentId) throws DatabaseException;

    List<Result> findByExam(int examId) throws DatabaseException;

    List<Result> findByStudent(int studentId) throws DatabaseException;
}
