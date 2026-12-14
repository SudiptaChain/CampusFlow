package com.campusflow.controller;

import com.campusflow.exception.CampusFlowException;
import com.campusflow.model.Course;
import com.campusflow.model.Enrollment;
import com.campusflow.model.enums.EnrollmentStatus;
import com.campusflow.model.enums.UserRole;
import com.campusflow.service.CourseService;
import com.campusflow.util.SessionManager;

import java.util.List;

public class CourseController {
    private final CourseService courseService;

    public CourseController(CourseService courseService) {
        this.courseService = courseService;
    }

    public Course createCourse(Course course) throws CampusFlowException {
        SessionManager.requireRole(UserRole.ADMIN);
        return courseService.createCourse(course);
    }

    public Course updateCourse(Course course) throws CampusFlowException {
        SessionManager.requireRole(UserRole.ADMIN);
        return courseService.updateCourse(course);
    }

    public void deleteCourse(int courseId) throws CampusFlowException {
        SessionManager.requireRole(UserRole.ADMIN);
        courseService.deleteCourse(courseId);
    }

    public void assignFaculty(int courseId, Integer facultyId) throws CampusFlowException {
        SessionManager.requireRole(UserRole.ADMIN);
        courseService.assignFaculty(courseId, facultyId);
    }

    public List<Course> getAllCourses() throws CampusFlowException {
        SessionManager.requireRole(UserRole.ADMIN, UserRole.FACULTY, UserRole.STUDENT);
        return courseService.getAllCourses();
    }

    public List<Course> searchCourses(String keyword) throws CampusFlowException {
        SessionManager.requireRole(UserRole.ADMIN, UserRole.FACULTY, UserRole.STUDENT);
        return courseService.searchCourses(keyword);
    }

    public List<Course> getCoursesForCurrentFaculty() throws CampusFlowException {
        SessionManager.requireRole(UserRole.FACULTY);
        if (SessionManager.getCurrentFaculty() == null) {
            throw new CampusFlowException("Faculty profile not linked to this account.");
        }
        return courseService.getCoursesByFaculty(SessionManager.getCurrentFaculty().getFacultyId());
    }

    public Enrollment enrollStudent(int studentId, int courseId, String academicYear) throws CampusFlowException {
        SessionManager.requireRole(UserRole.ADMIN);
        return courseService.enrollStudent(studentId, courseId, academicYear);
    }

    public void updateEnrollmentStatus(int enrollmentId, EnrollmentStatus status) throws CampusFlowException {
        SessionManager.requireRole(UserRole.ADMIN);
        courseService.updateEnrollmentStatus(enrollmentId, status);
    }

    public void removeEnrollment(int enrollmentId) throws CampusFlowException {
        SessionManager.requireRole(UserRole.ADMIN);
        courseService.removeEnrollment(enrollmentId);
    }

    public List<Enrollment> getEnrollmentsByCourse(int courseId) throws CampusFlowException {
        SessionManager.requireRole(UserRole.ADMIN, UserRole.FACULTY);
        return courseService.getEnrollmentsByCourse(courseId);
    }

    public List<Enrollment> getEnrollmentsByStudent(int studentId) throws CampusFlowException {
        SessionManager.requireRole(UserRole.ADMIN, UserRole.FACULTY, UserRole.STUDENT);
        if (SessionManager.hasRole(UserRole.STUDENT) && SessionManager.getCurrentStudent() != null
                && SessionManager.getCurrentStudent().getStudentId() != studentId) {
            throw new CampusFlowException("Students can only view their own enrollments.");
        }
        return courseService.getEnrollmentsByStudent(studentId);
    }
}
