package com.campusflow.controller;

import com.campusflow.exception.CampusFlowException;
import com.campusflow.model.Attendance;
import com.campusflow.model.dto.AttendanceSummary;
import com.campusflow.model.enums.UserRole;
import com.campusflow.service.AttendanceService;
import com.campusflow.util.SessionManager;

import java.time.LocalDate;
import java.util.List;

public class AttendanceController {
    private final AttendanceService attendanceService;

    public AttendanceController(AttendanceService attendanceService) {
        this.attendanceService = attendanceService;
    }

    public void markBatchAttendance(int courseId, LocalDate date, List<Attendance> records) throws CampusFlowException {
        SessionManager.requireRole(UserRole.ADMIN, UserRole.FACULTY);
        Integer facultyId = SessionManager.getCurrentFaculty() != null
                ? SessionManager.getCurrentFaculty().getFacultyId()
                : null;
        attendanceService.markBatchAttendance(courseId, date, records, facultyId);
    }

    public List<Attendance> getAttendanceByCourseAndDate(int courseId, LocalDate date) throws CampusFlowException {
        SessionManager.requireRole(UserRole.ADMIN, UserRole.FACULTY);
        return attendanceService.getAttendanceByCourseAndDate(courseId, date);
    }

    public List<Attendance> getStudentAttendanceHistory(int studentId) throws CampusFlowException {
        SessionManager.requireRole(UserRole.ADMIN, UserRole.FACULTY, UserRole.STUDENT);
        if (SessionManager.hasRole(UserRole.STUDENT) && SessionManager.getCurrentStudent() != null
                && SessionManager.getCurrentStudent().getStudentId() != studentId) {
            throw new CampusFlowException("Students can only view their own attendance history.");
        }
        return attendanceService.getStudentAttendanceHistory(studentId);
    }

    public List<AttendanceSummary> getStudentAttendanceSummaries(int studentId) throws CampusFlowException {
        SessionManager.requireRole(UserRole.ADMIN, UserRole.FACULTY, UserRole.STUDENT);
        if (SessionManager.hasRole(UserRole.STUDENT) && SessionManager.getCurrentStudent() != null
                && SessionManager.getCurrentStudent().getStudentId() != studentId) {
            throw new CampusFlowException("Students can only view their own attendance summaries.");
        }
        return attendanceService.getStudentAttendanceSummaries(studentId);
    }

    public List<AttendanceSummary> getCourseAttendanceReport(int courseId) throws CampusFlowException {
        SessionManager.requireRole(UserRole.ADMIN, UserRole.FACULTY);
        return attendanceService.getCourseAttendanceReport(courseId);
    }

    public List<AttendanceSummary> getLowAttendanceAlerts() throws CampusFlowException {
        SessionManager.requireRole(UserRole.ADMIN, UserRole.FACULTY);
        return attendanceService.getLowAttendanceAlerts();
    }
}
