package com.campusflow.service;

import com.campusflow.exception.CampusFlowException;
import com.campusflow.model.Department;

import java.util.List;

public interface DepartmentService {
    Department createDepartment(Department department) throws CampusFlowException;

    Department updateDepartment(Department department) throws CampusFlowException;

    void deleteDepartment(int departmentId) throws CampusFlowException;

    Department getDepartmentById(int departmentId) throws CampusFlowException;

    List<Department> getAllDepartments() throws CampusFlowException;
}
