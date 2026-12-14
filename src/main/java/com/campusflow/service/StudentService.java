package com.campusflow.service;

import com.campusflow.exception.CampusFlowException;
import com.campusflow.model.Student;

import java.util.List;

public interface StudentService {
    Student registerStudent(Student student, String username, String rawPassword) throws CampusFlowException;

    Student updateStudent(Student student) throws CampusFlowException;

    void deleteStudent(int studentId) throws CampusFlowException;

    Student getStudentById(int studentId) throws CampusFlowException;

    Student getStudentByCode(String studentCode) throws CampusFlowException;

    List<Student> searchStudents(String keyword) throws CampusFlowException;

    List<Student> getStudentsByDepartmentAndSemester(Integer departmentId, Integer semester) throws CampusFlowException;

    List<Student> getAllStudents() throws CampusFlowException;
}
