package com.campusflow.service;

import com.campusflow.exception.CampusFlowException;
import com.campusflow.model.Course;
import com.campusflow.model.Enrollment;
import com.campusflow.model.enums.EnrollmentStatus;

import java.util.List;

public interface CourseService {
    Course createCourse(Course course) throws CampusFlowException;

    Course updateCourse(Course course) throws CampusFlowException;

    void deleteCourse(int courseId) throws CampusFlowException;

    void assignFaculty(int courseId, Integer facultyId) throws CampusFlowException;

    List<Course> getAllCourses() throws CampusFlowException;

    List<Course> searchCourses(String keyword) throws CampusFlowException;

    List<Course> getCoursesByFaculty(int facultyId) throws CampusFlowException;

    List<Course> getCoursesByDepartment(int departmentId) throws CampusFlowException;

    Enrollment enrollStudent(int studentId, int courseId, String academicYear) throws CampusFlowException;

    void updateEnrollmentStatus(int enrollmentId, EnrollmentStatus status) throws CampusFlowException;

    void removeEnrollment(int enrollmentId) throws CampusFlowException;

    List<Enrollment> getEnrollmentsByCourse(int courseId) throws CampusFlowException;

    List<Enrollment> getEnrollmentsByStudent(int studentId) throws CampusFlowException;
}
