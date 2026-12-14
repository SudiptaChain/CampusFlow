package com.campusflow.service.impl;

import com.campusflow.dao.FacultyDao;
import com.campusflow.dao.StudentDao;
import com.campusflow.dao.UserDao;
import com.campusflow.exception.AuthenticationException;
import com.campusflow.exception.CampusFlowException;
import com.campusflow.exception.DuplicateRecordException;
import com.campusflow.exception.ResourceNotFoundException;
import com.campusflow.model.Faculty;
import com.campusflow.model.Student;
import com.campusflow.model.User;
import com.campusflow.model.enums.UserRole;
import com.campusflow.service.AuthService;
import com.campusflow.util.PasswordUtil;
import com.campusflow.util.SessionManager;
import com.campusflow.util.ValidationUtil;

import java.util.List;

public class AuthServiceImpl implements AuthService {
    private final UserDao userDao;
    private final StudentDao studentDao;
    private final FacultyDao facultyDao;

    public AuthServiceImpl(UserDao userDao, StudentDao studentDao, FacultyDao facultyDao) {
        this.userDao = userDao;
        this.studentDao = studentDao;
        this.facultyDao = facultyDao;
    }

    @Override
    public User login(String username, String password) throws CampusFlowException {
        String cleanUsername = ValidationUtil.requireNonEmpty(username, "Username");
        String cleanPassword = ValidationUtil.requireNonEmpty(password, "Password");

        User user = userDao.findByUsername(cleanUsername)
                .orElseThrow(() -> new AuthenticationException("Invalid username or password."));

        if (!user.isActive()) {
            throw new AuthenticationException("Account is deactivated. Please contact an administrator.");
        }

        if (!PasswordUtil.verifyPassword(cleanPassword, user.getPasswordHash())) {
            throw new AuthenticationException("Invalid username or password.");
        }

        userDao.updateLastLogin(user.getUserId());

        Student student = null;
        Faculty faculty = null;
        if (user.getRole() == UserRole.STUDENT) {
            student = studentDao.findByUserId(user.getUserId()).orElse(null);
        } else if (user.getRole() == UserRole.FACULTY) {
            faculty = facultyDao.findByUserId(user.getUserId()).orElse(null);
        }

        SessionManager.startSession(user, student, faculty);
        return user;
    }

    @Override
    public void logout() {
        SessionManager.clearSession();
    }

    @Override
    public void changePassword(int userId, String currentPassword, String newPassword) throws CampusFlowException {
        ValidationUtil.requireNonEmpty(currentPassword, "Current password");
        ValidationUtil.validatePasswordStrength(newPassword);

        User user = userDao.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User account not found."));

        if (!PasswordUtil.verifyPassword(currentPassword, user.getPasswordHash())) {
            throw new AuthenticationException("Current password is incorrect.");
        }

        String newHash = PasswordUtil.hashPassword(newPassword);
        userDao.updatePasswordHash(userId, newHash);
        user.setPasswordHash(newHash);
    }

    @Override
    public User createAdminUser(String username, String password, String fullName, String email) throws CampusFlowException {
        String cleanUsername = ValidationUtil.requireNonEmpty(username, "Username");
        ValidationUtil.validatePasswordStrength(password);
        String cleanName = ValidationUtil.requireNonEmpty(fullName, "Full name");
        String cleanEmail = ValidationUtil.validateEmail(email);

        if (userDao.findByUsername(cleanUsername).isPresent()) {
            throw new DuplicateRecordException("Username '" + cleanUsername + "' already exists.");
        }
        if (userDao.findByEmail(cleanEmail).isPresent()) {
            throw new DuplicateRecordException("Email '" + cleanEmail + "' is already registered.");
        }

        User user = new User();
        user.setUsername(cleanUsername);
        user.setPasswordHash(PasswordUtil.hashPassword(password));
        user.setRole(UserRole.ADMIN);
        user.setFullName(cleanName);
        user.setEmail(cleanEmail);
        user.setActive(true);
        return userDao.save(user);
    }

    @Override
    public void setUserActive(int userId, boolean active) throws CampusFlowException {
        userDao.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User account not found."));
        userDao.updateActiveStatus(userId, active);
    }

    @Override
    public void resetUserPassword(int userId, String newPassword) throws CampusFlowException {
        ValidationUtil.validatePasswordStrength(newPassword);
        userDao.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User account not found."));
        userDao.updatePasswordHash(userId, PasswordUtil.hashPassword(newPassword));
    }

    @Override
    public void updateUserRole(int userId, UserRole role) throws CampusFlowException {
        if (role == null) {
            throw new CampusFlowException("Role cannot be null.");
        }
        User user = userDao.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User account not found."));
        user.setRole(role);
        userDao.update(user);
    }

    @Override
    public List<User> listAllUsers() throws CampusFlowException {
        return userDao.findAll();
    }
}
