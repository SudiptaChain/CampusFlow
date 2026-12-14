package com.campusflow.util;

import com.campusflow.exception.AuthorizationException;
import com.campusflow.model.Faculty;
import com.campusflow.model.Student;
import com.campusflow.model.User;
import com.campusflow.model.enums.UserRole;

import java.util.Arrays;

/**
 * Holds the active authenticated user session and enforces role-based access control.
 */
public final class SessionManager {
    private static User currentUser;
    private static Student currentStudent;
    private static Faculty currentFaculty;

    private SessionManager() {
    }

    public static void startSession(User user, Student student, Faculty faculty) {
        currentUser = user;
        currentStudent = student;
        currentFaculty = faculty;
    }

    public static void clearSession() {
        currentUser = null;
        currentStudent = null;
        currentFaculty = null;
    }

    public static User getCurrentUser() {
        return currentUser;
    }

    public static Student getCurrentStudent() {
        return currentStudent;
    }

    public static Faculty getCurrentFaculty() {
        return currentFaculty;
    }

    public static boolean isLoggedIn() {
        return currentUser != null;
    }

    public static boolean hasRole(UserRole... allowedRoles) {
        if (currentUser == null || allowedRoles == null) {
            return false;
        }
        return Arrays.asList(allowedRoles).contains(currentUser.getRole());
    }

    public static void requireRole(UserRole... allowedRoles) throws AuthorizationException {
        if (!isLoggedIn()) {
            throw new AuthorizationException("Authentication required. Please log in first.");
        }
        if (!hasRole(allowedRoles)) {
            throw new AuthorizationException(
                    "Access denied for role " + currentUser.getRole().getDisplayName() + ".");
        }
    }
}
