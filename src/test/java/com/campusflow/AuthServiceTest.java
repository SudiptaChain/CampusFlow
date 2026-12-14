package com.campusflow;

import com.campusflow.InMemoryTestSupport.*;
import com.campusflow.exception.AuthenticationException;
import com.campusflow.exception.CampusFlowException;
import com.campusflow.model.User;
import com.campusflow.model.enums.UserRole;
import com.campusflow.service.AuthService;
import com.campusflow.service.impl.AuthServiceImpl;
import com.campusflow.util.PasswordUtil;
import com.campusflow.util.SessionManager;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class AuthServiceTest {
    private InMemoryUserDao userDao;
    private AuthService authService;

    @BeforeEach
    void setUp() throws CampusFlowException {
        userDao = new InMemoryUserDao();
        authService = new AuthServiceImpl(userDao, new InMemoryStudentDao(), new InMemoryFacultyDao());
        authService.createAdminUser("admin1", "Secure@123", "Test Admin", "admin1@campusflow.edu");
    }

    @AfterEach
    void tearDown() {
        SessionManager.clearSession();
    }

    @Test
    void shouldAuthenticateValidUserAndStoreBCryptHash() throws CampusFlowException {
        User stored = userDao.findByUsername("admin1").orElseThrow();
        assertNotEquals("Secure@123", stored.getPasswordHash());
        assertTrue(PasswordUtil.verifyPassword("Secure@123", stored.getPasswordHash()));

        User loggedIn = authService.login("admin1", "Secure@123");
        assertEquals(UserRole.ADMIN, loggedIn.getRole());
        assertTrue(SessionManager.isLoggedIn());
    }

    @Test
    void shouldRejectInvalidPassword() {
        assertThrows(AuthenticationException.class, () -> authService.login("admin1", "WrongPass"));
        assertFalse(SessionManager.isLoggedIn());
    }

    @Test
    void shouldRejectDeactivatedAccount() throws CampusFlowException {
        User u = userDao.findByUsername("admin1").orElseThrow();
        authService.setUserActive(u.getUserId(), false);
        assertThrows(AuthenticationException.class, () -> authService.login("admin1", "Secure@123"));
    }

    @Test
    void shouldChangePasswordWithValidCurrentPassword() throws CampusFlowException {
        User u = userDao.findByUsername("admin1").orElseThrow();
        authService.changePassword(u.getUserId(), "Secure@123", "NewPass@456");
        User loggedIn = authService.login("admin1", "NewPass@456");
        assertEquals("admin1", loggedIn.getUsername());
    }
}
