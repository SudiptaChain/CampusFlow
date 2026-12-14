package com.campusflow.model.dto;

import java.util.List;

/**
 * Aggregated analytics snapshot for the Admin dashboard and Reports module.
 */
public class DashboardSummary {
    private int totalStudents;
    private int totalFaculty;
    private int totalDepartments;
    private int totalCourses;
    private double overallAttendanceRate;
    private int lowAttendanceStudentsCount;
    private FeeSummary feeSummary;
    private PerformanceSummary performanceSummary;
    private List<DepartmentStat> departmentStats;

    public int getTotalStudents() {
        return totalStudents;
    }

    public void setTotalStudents(int totalStudents) {
        this.totalStudents = totalStudents;
    }

    public int getTotalFaculty() {
        return totalFaculty;
    }

    public void setTotalFaculty(int totalFaculty) {
        this.totalFaculty = totalFaculty;
    }

    public int getTotalDepartments() {
        return totalDepartments;
    }

    public void setTotalDepartments(int totalDepartments) {
        this.totalDepartments = totalDepartments;
    }

    public int getTotalCourses() {
        return totalCourses;
    }

    public void setTotalCourses(int totalCourses) {
        this.totalCourses = totalCourses;
    }

    public double getOverallAttendanceRate() {
        return overallAttendanceRate;
    }

    public void setOverallAttendanceRate(double overallAttendanceRate) {
        this.overallAttendanceRate = overallAttendanceRate;
    }

    public int getLowAttendanceStudentsCount() {
        return lowAttendanceStudentsCount;
    }

    public void setLowAttendanceStudentsCount(int lowAttendanceStudentsCount) {
        this.lowAttendanceStudentsCount = lowAttendanceStudentsCount;
    }

    public FeeSummary getFeeSummary() {
        return feeSummary;
    }

    public void setFeeSummary(FeeSummary feeSummary) {
        this.feeSummary = feeSummary;
    }

    public PerformanceSummary getPerformanceSummary() {
        return performanceSummary;
    }

    public void setPerformanceSummary(PerformanceSummary performanceSummary) {
        this.performanceSummary = performanceSummary;
    }

    public List<DepartmentStat> getDepartmentStats() {
        return departmentStats;
    }

    public void setDepartmentStats(List<DepartmentStat> departmentStats) {
        this.departmentStats = departmentStats;
    }
}
