package com.campusflow.service;

import com.campusflow.exception.CampusFlowException;
import com.campusflow.model.User;
import com.campusflow.model.enums.UserRole;

import java.util.List;

public interface AuthService {
    User login(String username, String password) throws CampusFlowException;

    void logout();

    void changePassword(int userId, String currentPassword, String newPassword) throws CampusFlowException;

    User createAdminUser(String username, String password, String fullName, String email) throws CampusFlowException;

    void setUserActive(int userId, boolean active) throws CampusFlowException;

    void resetUserPassword(int userId, String newPassword) throws CampusFlowException;

    void updateUserRole(int userId, UserRole role) throws CampusFlowException;

    List<User> listAllUsers() throws CampusFlowException;
}
