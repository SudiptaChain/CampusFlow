package com.campusflow.service.impl;

import com.campusflow.config.DatabaseConfig;
import com.campusflow.config.TransactionRunner;
import com.campusflow.dao.DepartmentDao;
import com.campusflow.dao.StudentDao;
import com.campusflow.dao.UserDao;
import com.campusflow.exception.CampusFlowException;
import com.campusflow.exception.DuplicateRecordException;
import com.campusflow.exception.ResourceNotFoundException;
import com.campusflow.exception.ValidationException;
import com.campusflow.model.Department;
import com.campusflow.model.Student;
import com.campusflow.model.User;
import com.campusflow.model.enums.StudentStatus;
import com.campusflow.model.enums.UserRole;
import com.campusflow.service.StudentService;
import com.campusflow.util.IdGenerator;
import com.campusflow.util.PasswordUtil;
import com.campusflow.util.ValidationUtil;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public class StudentServiceImpl implements StudentService {
    private final StudentDao studentDao;
    private final UserDao userDao;
    private final DepartmentDao departmentDao;
    private final TransactionRunner transactionRunner;

    public StudentServiceImpl(StudentDao studentDao, UserDao userDao, DepartmentDao departmentDao) {
        this(studentDao, userDao, departmentDao, DatabaseConfig::executeInTransaction);
    }

    public StudentServiceImpl(StudentDao studentDao, UserDao userDao, DepartmentDao departmentDao,
                              TransactionRunner transactionRunner) {
        this.studentDao = studentDao;
        this.userDao = userDao;
        this.departmentDao = departmentDao;
        this.transactionRunner = transactionRunner;
    }

    @Override
    public Student registerStudent(Student student, String username, String rawPassword) throws CampusFlowException {
        validateStudentFields(student);
        String cleanUsername = ValidationUtil.requireNonEmpty(username, "Username");
        ValidationUtil.validatePasswordStrength(rawPassword);

        Department department = departmentDao.findById(student.getDepartmentId())
                .orElseThrow(() -> new ResourceNotFoundException("Selected department does not exist."));

        if (userDao.findByUsername(cleanUsername).isPresent()) {
            throw new DuplicateRecordException("Username '" + cleanUsername + "' is already taken.");
        }
        if (userDao.findByEmail(student.getEmail()).isPresent() || studentDao.findByEmail(student.getEmail()).isPresent()) {
            throw new DuplicateRecordException("Email '" + student.getEmail() + "' is already registered.");
        }

        if (student.getStudentCode() == null || student.getStudentCode().trim().isEmpty()) {
            int seq = studentDao.getNextSequenceForDepartmentYear(department.getDepartmentId(), student.getAdmissionYear());
            String generatedCode = IdGenerator.generateStudentCode(student.getAdmissionYear(), department.getDepartmentCode(), seq);
            while (studentDao.findByStudentCode(generatedCode).isPresent()) {
                seq++;
                generatedCode = IdGenerator.generateStudentCode(student.getAdmissionYear(), department.getDepartmentCode(), seq);
            }
            student.setStudentCode(generatedCode);
        } else {
            String cleanCode = ValidationUtil.validateCode(student.getStudentCode(), "Student ID");
            if (studentDao.findByStudentCode(cleanCode).isPresent()) {
                throw new DuplicateRecordException("Student ID '" + cleanCode + "' already exists.");
            }
            student.setStudentCode(cleanCode);
        }

        if (student.getStatus() == null) {
            student.setStatus(StudentStatus.ACTIVE);
        }
        student.setDepartmentCode(department.getDepartmentCode());
        student.setDepartmentName(department.getDepartmentName());
        student.setUsername(cleanUsername);

        return transactionRunner.run(conn -> {
            User user = new User();
            user.setUsername(cleanUsername);
            user.setPasswordHash(PasswordUtil.hashPassword(rawPassword));
            user.setRole(UserRole.STUDENT);
            user.setFullName(student.getFullName());
            user.setEmail(student.getEmail());
            user.setActive(student.getStatus() == StudentStatus.ACTIVE);

            User savedUser = userDao.save(conn, user);
            student.setUserId(savedUser.getUserId());
            return studentDao.save(conn, student);
        });
    }

    @Override
    public Student updateStudent(Student student) throws CampusFlowException {
        validateStudentFields(student);
        Student existing = studentDao.findById(student.getStudentId())
                .orElseThrow(() -> new ResourceNotFoundException("Student record not found."));

        Department department = departmentDao.findById(student.getDepartmentId())
                .orElseThrow(() -> new ResourceNotFoundException("Selected department does not exist."));

        Optional<Student> byEmail = studentDao.findByEmail(student.getEmail());
        if (byEmail.isPresent() && byEmail.get().getStudentId() != student.getStudentId()) {
            throw new DuplicateRecordException("Email '" + student.getEmail() + "' belongs to another student.");
        }

        Optional<User> userByEmail = userDao.findByEmail(student.getEmail());
        if (userByEmail.isPresent() && userByEmail.get().getUserId() != existing.getUserId()) {
            throw new DuplicateRecordException("Email '" + student.getEmail() + "' belongs to another user account.");
        }

        student.setUserId(existing.getUserId());
        student.setStudentCode(existing.getStudentCode());
        student.setUsername(existing.getUsername());
        student.setDepartmentCode(department.getDepartmentCode());
        student.setDepartmentName(department.getDepartmentName());
        if (student.getStatus() == null) {
            student.setStatus(existing.getStatus());
        }

        return transactionRunner.run(conn -> {
            studentDao.update(conn, student);
            Optional<User> linkedUser = userDao.findById(existing.getUserId());
            if (linkedUser.isPresent()) {
                User u = linkedUser.get();
                u.setFullName(student.getFullName());
                u.setEmail(student.getEmail());
                u.setActive(student.getStatus() != StudentStatus.INACTIVE);
                userDao.update(conn, u);
            }
            return student;
        });
    }

    @Override
    public void deleteStudent(int studentId) throws CampusFlowException {
        Student existing = studentDao.findById(studentId)
                .orElseThrow(() -> new ResourceNotFoundException("Student record not found."));

        transactionRunner.run(conn -> {
            studentDao.deleteById(studentId);
            userDao.deleteById(conn, existing.getUserId());
            return null;
        });
    }

    @Override
    public Student getStudentById(int studentId) throws CampusFlowException {
        return studentDao.findById(studentId)
                .orElseThrow(() -> new ResourceNotFoundException("Student not found."));
    }

    @Override
    public Student getStudentByCode(String studentCode) throws CampusFlowException {
        String cleanCode = ValidationUtil.requireNonEmpty(studentCode, "Student ID");
        return studentDao.findByStudentCode(cleanCode)
                .orElseThrow(() -> new ResourceNotFoundException("Student not found with ID: " + cleanCode));
    }

    @Override
    public List<Student> searchStudents(String keyword) throws CampusFlowException {
        if (keyword == null || keyword.trim().isEmpty()) {
            return studentDao.findAll();
        }
        return studentDao.search(keyword.trim());
    }

    @Override
    public List<Student> getStudentsByDepartmentAndSemester(Integer departmentId, Integer semester) throws CampusFlowException {
        return studentDao.findByDepartmentAndSemester(departmentId, semester);
    }

    @Override
    public List<Student> getAllStudents() throws CampusFlowException {
        return studentDao.findAll();
    }

    private void validateStudentFields(Student s) throws CampusFlowException {
        if (s == null) {
            throw new ValidationException("Student details cannot be null.");
        }
        s.setFullName(ValidationUtil.requireNonEmpty(s.getFullName(), "Full name"));
        s.setEmail(ValidationUtil.validateEmail(s.getEmail()));
        s.setPhone(ValidationUtil.validatePhone(s.getPhone()));
        ValidationUtil.validateSemester(s.getCurrentSemester());

        if (s.getDateOfBirth() == null) {
            throw new ValidationException("Date of birth is required.");
        }
        if (s.getDateOfBirth().isAfter(LocalDate.now().minusYears(14))) {
            throw new ValidationException("Student must be at least 14 years old.");
        }
        if (s.getGender() == null) {
            throw new ValidationException("Gender is required.");
        }
        int currentYear = LocalDate.now().getYear();
        if (s.getAdmissionYear() < 1990 || s.getAdmissionYear() > currentYear + 1) {
            throw new ValidationException("Admission year must be valid (1990 - " + (currentYear + 1) + ").");
        }
    }
}
