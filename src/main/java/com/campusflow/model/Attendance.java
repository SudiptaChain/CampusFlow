package com.campusflow.model;

import com.campusflow.model.enums.AttendanceStatus;

import java.time.LocalDate;

/**
 * Represents a daily attendance entry for a student in a course.
 */
public class Attendance extends BaseEntity {
    private int attendanceId;
    private int studentId;
    private String studentCode;
    private String studentName;
    private int courseId;
    private String courseCode;
    private String courseName;
    private LocalDate attendanceDate;
    private AttendanceStatus status;
    private Integer markedByFacultyId;
    private String markedByName;
    private String remarks;

    public int getAttendanceId() {
        return attendanceId;
    }

    public void setAttendanceId(int attendanceId) {
        this.attendanceId = attendanceId;
    }

    public int getStudentId() {
        return studentId;
    }

    public void setStudentId(int studentId) {
        this.studentId = studentId;
    }

    public String getStudentCode() {
        return studentCode;
    }

    public void setStudentCode(String studentCode) {
        this.studentCode = studentCode;
    }

    public String getStudentName() {
        return studentName;
    }

    public void setStudentName(String studentName) {
        this.studentName = studentName;
    }

    public int getCourseId() {
        return courseId;
    }

    public void setCourseId(int courseId) {
        this.courseId = courseId;
    }

    public String getCourseCode() {
        return courseCode;
    }

    public void setCourseCode(String courseCode) {
        this.courseCode = courseCode;
    }

    public String getCourseName() {
        return courseName;
    }

    public void setCourseName(String courseName) {
        this.courseName = courseName;
    }

    public LocalDate getAttendanceDate() {
        return attendanceDate;
    }

    public void setAttendanceDate(LocalDate attendanceDate) {
        this.attendanceDate = attendanceDate;
    }

    public AttendanceStatus getStatus() {
        return status;
    }

    public void setStatus(AttendanceStatus status) {
        this.status = status;
    }

    public Integer getMarkedByFacultyId() {
        return markedByFacultyId;
    }

    public void setMarkedByFacultyId(Integer markedByFacultyId) {
        this.markedByFacultyId = markedByFacultyId;
    }

    public String getMarkedByName() {
        return markedByName;
    }

    public void setMarkedByName(String markedByName) {
        this.markedByName = markedByName;
    }

    public String getRemarks() {
        return remarks;
    }

    public void setRemarks(String remarks) {
        this.remarks = remarks;
    }

    @Override
    public String getDisplayTitle() {
        return studentCode + " (" + attendanceDate + "): " + status;
    }
}
