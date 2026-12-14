package com.campusflow.controller;

import com.campusflow.exception.CampusFlowException;
import com.campusflow.model.Department;
import com.campusflow.model.enums.UserRole;
import com.campusflow.service.DepartmentService;
import com.campusflow.util.SessionManager;

import java.util.List;

public class DepartmentController {
    private final DepartmentService departmentService;

    public DepartmentController(DepartmentService departmentService) {
        this.departmentService = departmentService;
    }

    public Department createDepartment(Department department) throws CampusFlowException {
        SessionManager.requireRole(UserRole.ADMIN);
        return departmentService.createDepartment(department);
    }

    public Department updateDepartment(Department department) throws CampusFlowException {
        SessionManager.requireRole(UserRole.ADMIN);
        return departmentService.updateDepartment(department);
    }

    public void deleteDepartment(int departmentId) throws CampusFlowException {
        SessionManager.requireRole(UserRole.ADMIN);
        departmentService.deleteDepartment(departmentId);
    }

    public List<Department> getAllDepartments() throws CampusFlowException {
        SessionManager.requireRole(UserRole.ADMIN, UserRole.FACULTY, UserRole.STUDENT);
        return departmentService.getAllDepartments();
    }
}
