package com.campusflow.model;

import com.campusflow.model.enums.FacultyStatus;

import java.time.LocalDate;

/**
 * Represents a faculty member teaching courses within a department.
 */
public class Faculty extends Person {
    private int facultyId;
    private String facultyCode;
    private String username;
    private String departmentCode;
    private String designation;
    private String qualification;
    private String specialization;
    private LocalDate joiningDate;
    private FacultyStatus status;

    public int getFacultyId() {
        return facultyId;
    }

    public void setFacultyId(int facultyId) {
        this.facultyId = facultyId;
    }

    public String getFacultyCode() {
        return facultyCode;
    }

    public void setFacultyCode(String facultyCode) {
        this.facultyCode = facultyCode;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getDepartmentCode() {
        return departmentCode;
    }

    public void setDepartmentCode(String departmentCode) {
        this.departmentCode = departmentCode;
    }

    public String getDesignation() {
        return designation;
    }

    public void setDesignation(String designation) {
        this.designation = designation;
    }

    public String getQualification() {
        return qualification;
    }

    public void setQualification(String qualification) {
        this.qualification = qualification;
    }

    public String getSpecialization() {
        return specialization;
    }

    public void setSpecialization(String specialization) {
        this.specialization = specialization;
    }

    public LocalDate getJoiningDate() {
        return joiningDate;
    }

    public void setJoiningDate(LocalDate joiningDate) {
        this.joiningDate = joiningDate;
    }

    public FacultyStatus getStatus() {
        return status;
    }

    public void setStatus(FacultyStatus status) {
        this.status = status;
    }

    @Override
    public String getIdentifierCode() {
        return facultyCode;
    }

    @Override
    public String getRoleLabel() {
        return "Faculty";
    }

    @Override
    public String getDisplayTitle() {
        return facultyCode + " - " + getFullName();
    }

    @Override
    public String toString() {
        return getDisplayTitle();
    }
}
