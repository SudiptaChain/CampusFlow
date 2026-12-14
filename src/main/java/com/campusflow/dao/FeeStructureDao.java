package com.campusflow.dao;

import com.campusflow.exception.DatabaseException;
import com.campusflow.model.FeeStructure;

import java.util.Optional;

public interface FeeStructureDao extends CrudDao<FeeStructure, Integer> {
    Optional<FeeStructure> findByDeptSemesterYear(int departmentId, int semester, String academicYear) throws DatabaseException;
}
