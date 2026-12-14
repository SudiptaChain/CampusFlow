package com.campusflow.controller;

import com.campusflow.exception.CampusFlowException;
import com.campusflow.model.User;
import com.campusflow.model.enums.UserRole;
import com.campusflow.service.AuthService;
import com.campusflow.util.SessionManager;

import java.util.List;

public class AuthController {
    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    public User login(String username, String password) throws CampusFlowException {
        return authService.login(username, password);
    }

    public void logout() {
        authService.logout();
    }

    public void changeOwnPassword(String currentPassword, String newPassword) throws CampusFlowException {
        User current = SessionManager.getCurrentUser();
        if (current == null) {
            throw new CampusFlowException("No active session.");
        }
        authService.changePassword(current.getUserId(), currentPassword, newPassword);
    }

    public List<User> listUsers() throws CampusFlowException {
        SessionManager.requireRole(UserRole.ADMIN);
        return authService.listAllUsers();
    }

    public User createAdminUser(String username, String password, String fullName, String email) throws CampusFlowException {
        SessionManager.requireRole(UserRole.ADMIN);
        return authService.createAdminUser(username, password, fullName, email);
    }

    public void setUserActive(int userId, boolean active) throws CampusFlowException {
        SessionManager.requireRole(UserRole.ADMIN);
        if (SessionManager.getCurrentUser() != null && SessionManager.getCurrentUser().getUserId() == userId && !active) {
            throw new CampusFlowException("You cannot deactivate your own active administrator account.");
        }
        authService.setUserActive(userId, active);
    }

    public void resetUserPassword(int userId, String newPassword) throws CampusFlowException {
        SessionManager.requireRole(UserRole.ADMIN);
        authService.resetUserPassword(userId, newPassword);
    }
}
