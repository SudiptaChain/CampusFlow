package com.campusflow.service.impl;

import com.campusflow.dao.DepartmentDao;
import com.campusflow.exception.CampusFlowException;
import com.campusflow.exception.DuplicateRecordException;
import com.campusflow.exception.ResourceNotFoundException;
import com.campusflow.model.Department;
import com.campusflow.service.DepartmentService;
import com.campusflow.util.ValidationUtil;

import java.util.List;
import java.util.Optional;

public class DepartmentServiceImpl implements DepartmentService {
    private final DepartmentDao departmentDao;

    public DepartmentServiceImpl(DepartmentDao departmentDao) {
        this.departmentDao = departmentDao;
    }

    @Override
    public Department createDepartment(Department department) throws CampusFlowException {
        validateDepartment(department);
        if (departmentDao.findByCode(department.getDepartmentCode()).isPresent()) {
            throw new DuplicateRecordException("Department code '" + department.getDepartmentCode() + "' already exists.");
        }
        if (departmentDao.findByName(department.getDepartmentName()).isPresent()) {
            throw new DuplicateRecordException("Department name '" + department.getDepartmentName() + "' already exists.");
        }
        return departmentDao.save(department);
    }

    @Override
    public Department updateDepartment(Department department) throws CampusFlowException {
        validateDepartment(department);
        departmentDao.findById(department.getDepartmentId())
                .orElseThrow(() -> new ResourceNotFoundException("Department not found."));

        Optional<Department> byCode = departmentDao.findByCode(department.getDepartmentCode());
        if (byCode.isPresent() && byCode.get().getDepartmentId() != department.getDepartmentId()) {
            throw new DuplicateRecordException("Department code '" + department.getDepartmentCode() + "' is already used.");
        }
        Optional<Department> byName = departmentDao.findByName(department.getDepartmentName());
        if (byName.isPresent() && byName.get().getDepartmentId() != department.getDepartmentId()) {
            throw new DuplicateRecordException("Department name '" + department.getDepartmentName() + "' is already used.");
        }

        departmentDao.update(department);
        return department;
    }

    @Override
    public void deleteDepartment(int departmentId) throws CampusFlowException {
        departmentDao.findById(departmentId)
                .orElseThrow(() -> new ResourceNotFoundException("Department not found."));
        departmentDao.deleteById(departmentId);
    }

    @Override
    public Department getDepartmentById(int departmentId) throws CampusFlowException {
        return departmentDao.findById(departmentId)
                .orElseThrow(() -> new ResourceNotFoundException("Department not found."));
    }

    @Override
    public List<Department> getAllDepartments() throws CampusFlowException {
        return departmentDao.findAll();
    }

    private void validateDepartment(Department department) throws CampusFlowException {
        if (department == null) {
            throw new CampusFlowException("Department details cannot be null.");
        }
        department.setDepartmentCode(ValidationUtil.validateCode(department.getDepartmentCode(), "Department code"));
        department.setDepartmentName(ValidationUtil.requireNonEmpty(department.getDepartmentName(), "Department name"));
    }
}
