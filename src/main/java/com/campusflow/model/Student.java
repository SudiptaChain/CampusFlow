package com.campusflow.model;

import com.campusflow.model.enums.Gender;
import com.campusflow.model.enums.StudentStatus;

import java.time.LocalDate;

/**
 * Represents a student enrolled in the institution.
 */
public class Student extends Person {
    private int studentId;
    private String studentCode;
    private String username;
    private String departmentCode;
    private LocalDate dateOfBirth;
    private Gender gender;
    private String address;
    private int currentSemester;
    private int admissionYear;
    private StudentStatus status;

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

    public LocalDate getDateOfBirth() {
        return dateOfBirth;
    }

    public void setDateOfBirth(LocalDate dateOfBirth) {
        this.dateOfBirth = dateOfBirth;
    }

    public Gender getGender() {
        return gender;
    }

    public void setGender(Gender gender) {
        this.gender = gender;
    }

    public String getAddress() {
        return address;
    }

    public void setAddress(String address) {
        this.address = address;
    }

    public int getCurrentSemester() {
        return currentSemester;
    }

    public void setCurrentSemester(int currentSemester) {
        this.currentSemester = currentSemester;
    }

    public int getAdmissionYear() {
        return admissionYear;
    }

    public void setAdmissionYear(int admissionYear) {
        this.admissionYear = admissionYear;
    }

    public StudentStatus getStatus() {
        return status;
    }

    public void setStatus(StudentStatus status) {
        this.status = status;
    }

    @Override
    public String getIdentifierCode() {
        return studentCode;
    }

    @Override
    public String getRoleLabel() {
        return "Student";
    }

    @Override
    public String getDisplayTitle() {
        return studentCode + " - " + getFullName();
    }

    @Override
    public String toString() {
        return getDisplayTitle();
    }
}
