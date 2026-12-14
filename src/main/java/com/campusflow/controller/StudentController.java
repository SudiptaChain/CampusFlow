package com.campusflow.controller;

import com.campusflow.exception.CampusFlowException;
import com.campusflow.model.Student;
import com.campusflow.model.enums.UserRole;
import com.campusflow.service.StudentService;
import com.campusflow.util.SessionManager;

import java.util.List;

public class StudentController {
    private final StudentService studentService;

    public StudentController(StudentService studentService) {
        this.studentService = studentService;
    }

    public Student registerStudent(Student student, String username, String password) throws CampusFlowException {
        SessionManager.requireRole(UserRole.ADMIN);
        return studentService.registerStudent(student, username, password);
    }

    public Student updateStudent(Student student) throws CampusFlowException {
        SessionManager.requireRole(UserRole.ADMIN);
        return studentService.updateStudent(student);
    }

    public void deleteStudent(int studentId) throws CampusFlowException {
        SessionManager.requireRole(UserRole.ADMIN);
        studentService.deleteStudent(studentId);
    }

    public Student getStudentById(int studentId) throws CampusFlowException {
        SessionManager.requireRole(UserRole.ADMIN, UserRole.FACULTY, UserRole.STUDENT);
        if (SessionManager.hasRole(UserRole.STUDENT) && SessionManager.getCurrentStudent() != null
                && SessionManager.getCurrentStudent().getStudentId() != studentId) {
            throw new CampusFlowException("Students can only view their own profile.");
        }
        return studentService.getStudentById(studentId);
    }

    public List<Student> searchStudents(String keyword) throws CampusFlowException {
        SessionManager.requireRole(UserRole.ADMIN, UserRole.FACULTY);
        return studentService.searchStudents(keyword);
    }

    public List<Student> getAllStudents() throws CampusFlowException {
        SessionManager.requireRole(UserRole.ADMIN, UserRole.FACULTY);
        return studentService.getAllStudents();
    }
}
