package com.campusflow.controller;

import com.campusflow.exception.CampusFlowException;
import com.campusflow.model.Faculty;
import com.campusflow.model.enums.UserRole;
import com.campusflow.service.FacultyService;
import com.campusflow.util.SessionManager;

import java.util.List;

public class FacultyController {
    private final FacultyService facultyService;

    public FacultyController(FacultyService facultyService) {
        this.facultyService = facultyService;
    }

    public Faculty registerFaculty(Faculty faculty, String username, String password) throws CampusFlowException {
        SessionManager.requireRole(UserRole.ADMIN);
        return facultyService.registerFaculty(faculty, username, password);
    }

    public Faculty updateFaculty(Faculty faculty) throws CampusFlowException {
        SessionManager.requireRole(UserRole.ADMIN);
        return facultyService.updateFaculty(faculty);
    }

    public void deleteFaculty(int facultyId) throws CampusFlowException {
        SessionManager.requireRole(UserRole.ADMIN);
        facultyService.deleteFaculty(facultyId);
    }

    public List<Faculty> searchFaculty(String keyword) throws CampusFlowException {
        SessionManager.requireRole(UserRole.ADMIN, UserRole.FACULTY);
        return facultyService.searchFaculty(keyword);
    }

    public List<Faculty> getAllFaculty() throws CampusFlowException {
        SessionManager.requireRole(UserRole.ADMIN, UserRole.FACULTY);
        return facultyService.getAllFaculty();
    }
}
