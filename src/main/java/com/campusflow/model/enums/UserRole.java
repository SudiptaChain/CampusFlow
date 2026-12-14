package com.campusflow.model.enums;

public enum UserRole {
    ADMIN("Administrator"),
    FACULTY("Faculty"),
    STUDENT("Student");

    private final String displayName;

    UserRole(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}
