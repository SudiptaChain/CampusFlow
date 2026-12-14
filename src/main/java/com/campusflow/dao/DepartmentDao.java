package com.campusflow.dao;

import com.campusflow.exception.DatabaseException;
import com.campusflow.model.Department;

import java.util.Optional;

public interface DepartmentDao extends CrudDao<Department, Integer> {
    Optional<Department> findByCode(String departmentCode) throws DatabaseException;

    Optional<Department> findByName(String departmentName) throws DatabaseException;
}
