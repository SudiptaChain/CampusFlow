package com.campusflow.service;

import com.campusflow.exception.CampusFlowException;
import com.campusflow.model.Faculty;

import java.util.List;

public interface FacultyService {
    Faculty registerFaculty(Faculty faculty, String username, String rawPassword) throws CampusFlowException;

    Faculty updateFaculty(Faculty faculty) throws CampusFlowException;

    void deleteFaculty(int facultyId) throws CampusFlowException;

    Faculty getFacultyById(int facultyId) throws CampusFlowException;

    List<Faculty> searchFaculty(String keyword) throws CampusFlowException;

    List<Faculty> getAllFaculty() throws CampusFlowException;
}
