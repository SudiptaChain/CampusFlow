package com.campusflow.service;

import com.campusflow.exception.CampusFlowException;
import com.campusflow.model.Attendance;
import com.campusflow.model.dto.AttendanceSummary;

import java.time.LocalDate;
import java.util.List;

public interface AttendanceService {
    void markBatchAttendance(int courseId, LocalDate date, List<Attendance> records, Integer facultyId) throws CampusFlowException;

    List<Attendance> getAttendanceByCourseAndDate(int courseId, LocalDate date) throws CampusFlowException;

    List<Attendance> getStudentAttendanceHistory(int studentId) throws CampusFlowException;

    List<AttendanceSummary> getStudentAttendanceSummaries(int studentId) throws CampusFlowException;

    List<AttendanceSummary> getCourseAttendanceReport(int courseId) throws CampusFlowException;

    List<AttendanceSummary> getLowAttendanceAlerts() throws CampusFlowException;

    double calculateAttendancePercentage(int presentCount, int totalClasses);
}
