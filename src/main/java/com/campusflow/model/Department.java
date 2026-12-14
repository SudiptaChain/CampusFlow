package com.campusflow.model;

/**
 * Represents an academic department (e.g. CSE, ECE, ME).
 */
public class Department extends BaseEntity {
    private int departmentId;
    private String departmentCode;
    private String departmentName;
    private String headOfDepartment;
    private String description;

    public int getDepartmentId() {
        return departmentId;
    }

    public void setDepartmentId(int departmentId) {
        this.departmentId = departmentId;
    }

    public String getDepartmentCode() {
        return departmentCode;
    }

    public void setDepartmentCode(String departmentCode) {
        this.departmentCode = departmentCode;
    }

    public String getDepartmentName() {
        return departmentName;
    }

    public void setDepartmentName(String departmentName) {
        this.departmentName = departmentName;
    }

    public String getHeadOfDepartment() {
        return headOfDepartment;
    }

    public void setHeadOfDepartment(String headOfDepartment) {
        this.headOfDepartment = headOfDepartment;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    @Override
    public String getDisplayTitle() {
        return departmentCode + " - " + departmentName;
    }

    @Override
    public String toString() {
        return getDisplayTitle();
    }
}
