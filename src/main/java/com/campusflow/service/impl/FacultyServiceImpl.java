package com.campusflow.service.impl;

import com.campusflow.config.DatabaseConfig;
import com.campusflow.config.TransactionRunner;
import com.campusflow.dao.DepartmentDao;
import com.campusflow.dao.FacultyDao;
import com.campusflow.dao.UserDao;
import com.campusflow.exception.CampusFlowException;
import com.campusflow.exception.DuplicateRecordException;
import com.campusflow.exception.ResourceNotFoundException;
import com.campusflow.exception.ValidationException;
import com.campusflow.model.Department;
import com.campusflow.model.Faculty;
import com.campusflow.model.User;
import com.campusflow.model.enums.FacultyStatus;
import com.campusflow.model.enums.UserRole;
import com.campusflow.service.FacultyService;
import com.campusflow.util.IdGenerator;
import com.campusflow.util.PasswordUtil;
import com.campusflow.util.ValidationUtil;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public class FacultyServiceImpl implements FacultyService {
    private final FacultyDao facultyDao;
    private final UserDao userDao;
    private final DepartmentDao departmentDao;
    private final TransactionRunner transactionRunner;

    public FacultyServiceImpl(FacultyDao facultyDao, UserDao userDao, DepartmentDao departmentDao) {
        this(facultyDao, userDao, departmentDao, DatabaseConfig::executeInTransaction);
    }

    public FacultyServiceImpl(FacultyDao facultyDao, UserDao userDao, DepartmentDao departmentDao,
                              TransactionRunner transactionRunner) {
        this.facultyDao = facultyDao;
        this.userDao = userDao;
        this.departmentDao = departmentDao;
        this.transactionRunner = transactionRunner;
    }

    @Override
    public Faculty registerFaculty(Faculty faculty, String username, String rawPassword) throws CampusFlowException {
        validateFaculty(faculty);
        String cleanUsername = ValidationUtil.requireNonEmpty(username, "Username");
        ValidationUtil.validatePasswordStrength(rawPassword);

        Department department = departmentDao.findById(faculty.getDepartmentId())
                .orElseThrow(() -> new ResourceNotFoundException("Selected department does not exist."));

        if (userDao.findByUsername(cleanUsername).isPresent()) {
            throw new DuplicateRecordException("Username '" + cleanUsername + "' is already taken.");
        }
        if (userDao.findByEmail(faculty.getEmail()).isPresent() || facultyDao.findByEmail(faculty.getEmail()).isPresent()) {
            throw new DuplicateRecordException("Email '" + faculty.getEmail() + "' is already registered.");
        }

        if (faculty.getFacultyCode() == null || faculty.getFacultyCode().trim().isEmpty()) {
            int year = faculty.getJoiningDate().getYear();
            int seq = facultyDao.getNextSequenceForDepartmentYear(department.getDepartmentId(), year);
            String generated = IdGenerator.generateFacultyCode(year, department.getDepartmentCode(), seq);
            while (facultyDao.findByFacultyCode(generated).isPresent()) {
                seq++;
                generated = IdGenerator.generateFacultyCode(year, department.getDepartmentCode(), seq);
            }
            faculty.setFacultyCode(generated);
        } else {
            String cleanCode = ValidationUtil.validateCode(faculty.getFacultyCode(), "Faculty ID");
            if (facultyDao.findByFacultyCode(cleanCode).isPresent()) {
                throw new DuplicateRecordException("Faculty ID '" + cleanCode + "' already exists.");
            }
            faculty.setFacultyCode(cleanCode);
        }

        if (faculty.getStatus() == null) {
            faculty.setStatus(FacultyStatus.ACTIVE);
        }
        faculty.setDepartmentCode(department.getDepartmentCode());
        faculty.setDepartmentName(department.getDepartmentName());
        faculty.setUsername(cleanUsername);

        return transactionRunner.run(conn -> {
            User user = new User();
            user.setUsername(cleanUsername);
            user.setPasswordHash(PasswordUtil.hashPassword(rawPassword));
            user.setRole(UserRole.FACULTY);
            user.setFullName(faculty.getFullName());
            user.setEmail(faculty.getEmail());
            user.setActive(faculty.getStatus() != FacultyStatus.INACTIVE);

            User savedUser = userDao.save(conn, user);
            faculty.setUserId(savedUser.getUserId());
            return facultyDao.save(conn, faculty);
        });
    }

    @Override
    public Faculty updateFaculty(Faculty faculty) throws CampusFlowException {
        validateFaculty(faculty);
        Faculty existing = facultyDao.findById(faculty.getFacultyId())
                .orElseThrow(() -> new ResourceNotFoundException("Faculty record not found."));

        Department department = departmentDao.findById(faculty.getDepartmentId())
                .orElseThrow(() -> new ResourceNotFoundException("Selected department does not exist."));

        Optional<Faculty> byEmail = facultyDao.findByEmail(faculty.getEmail());
        if (byEmail.isPresent() && byEmail.get().getFacultyId() != faculty.getFacultyId()) {
            throw new DuplicateRecordException("Email '" + faculty.getEmail() + "' belongs to another faculty member.");
        }

        faculty.setUserId(existing.getUserId());
        faculty.setFacultyCode(existing.getFacultyCode());
        faculty.setUsername(existing.getUsername());
        faculty.setDepartmentCode(department.getDepartmentCode());
        faculty.setDepartmentName(department.getDepartmentName());
        if (faculty.getStatus() == null) {
            faculty.setStatus(existing.getStatus());
        }

        return transactionRunner.run(conn -> {
            facultyDao.update(conn, faculty);
            Optional<User> linkedUser = userDao.findById(existing.getUserId());
            if (linkedUser.isPresent()) {
                User u = linkedUser.get();
                u.setFullName(faculty.getFullName());
                u.setEmail(faculty.getEmail());
                u.setActive(faculty.getStatus() != FacultyStatus.INACTIVE);
                userDao.update(conn, u);
            }
            return faculty;
        });
    }

    @Override
    public void deleteFaculty(int facultyId) throws CampusFlowException {
        Faculty existing = facultyDao.findById(facultyId)
                .orElseThrow(() -> new ResourceNotFoundException("Faculty record not found."));

        transactionRunner.run(conn -> {
            facultyDao.deleteById(facultyId);
            userDao.deleteById(conn, existing.getUserId());
            return null;
        });
    }

    @Override
    public Faculty getFacultyById(int facultyId) throws CampusFlowException {
        return facultyDao.findById(facultyId)
                .orElseThrow(() -> new ResourceNotFoundException("Faculty member not found."));
    }

    @Override
    public List<Faculty> searchFaculty(String keyword) throws CampusFlowException {
        if (keyword == null || keyword.trim().isEmpty()) {
            return facultyDao.findAll();
        }
        return facultyDao.search(keyword.trim());
    }

    @Override
    public List<Faculty> getAllFaculty() throws CampusFlowException {
        return facultyDao.findAll();
    }

    private void validateFaculty(Faculty f) throws CampusFlowException {
        if (f == null) {
            throw new ValidationException("Faculty details cannot be null.");
        }
        f.setFullName(ValidationUtil.requireNonEmpty(f.getFullName(), "Full name"));
        f.setEmail(ValidationUtil.validateEmail(f.getEmail()));
        f.setPhone(ValidationUtil.validatePhone(f.getPhone()));
        f.setDesignation(ValidationUtil.requireNonEmpty(f.getDesignation(), "Designation"));
        f.setQualification(ValidationUtil.requireNonEmpty(f.getQualification(), "Qualification"));
        if (f.getJoiningDate() == null) {
            f.setJoiningDate(LocalDate.now());
        }
    }
}
