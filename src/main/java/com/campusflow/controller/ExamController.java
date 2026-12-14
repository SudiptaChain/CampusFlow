package com.campusflow.controller;

import com.campusflow.exception.CampusFlowException;
import com.campusflow.model.Examination;
import com.campusflow.model.Result;
import com.campusflow.model.dto.PerformanceSummary;
import com.campusflow.model.dto.SemesterResultReport;
import com.campusflow.model.enums.UserRole;
import com.campusflow.service.ExaminationService;
import com.campusflow.util.SessionManager;

import java.util.List;

public class ExamController {
    private final ExaminationService examinationService;

    public ExamController(ExaminationService examinationService) {
        this.examinationService = examinationService;
    }

    public Examination createExamination(Examination exam) throws CampusFlowException {
        SessionManager.requireRole(UserRole.ADMIN, UserRole.FACULTY);
        return examinationService.createExamination(exam);
    }

    public Examination updateExamination(Examination exam) throws CampusFlowException {
        SessionManager.requireRole(UserRole.ADMIN, UserRole.FACULTY);
        return examinationService.updateExamination(exam);
    }

    public void deleteExamination(int examId) throws CampusFlowException {
        SessionManager.requireRole(UserRole.ADMIN);
        examinationService.deleteExamination(examId);
    }

    public List<Examination> getAllExaminations() throws CampusFlowException {
        SessionManager.requireRole(UserRole.ADMIN, UserRole.FACULTY, UserRole.STUDENT);
        return examinationService.getAllExaminations();
    }

    public List<Examination> getExaminationsByCourse(int courseId) throws CampusFlowException {
        SessionManager.requireRole(UserRole.ADMIN, UserRole.FACULTY);
        return examinationService.getExaminationsByCourse(courseId);
    }

    public void enterBatchResults(int examId, List<Result> results) throws CampusFlowException {
        SessionManager.requireRole(UserRole.ADMIN, UserRole.FACULTY);
        Integer facultyId = SessionManager.getCurrentFaculty() != null
                ? SessionManager.getCurrentFaculty().getFacultyId()
                : null;
        examinationService.enterBatchResults(examId, results, facultyId);
    }

    public List<Result> getResultsByExam(int examId) throws CampusFlowException {
        SessionManager.requireRole(UserRole.ADMIN, UserRole.FACULTY);
        return examinationService.getResultsByExam(examId);
    }

    public List<Result> getResultsByStudent(int studentId) throws CampusFlowException {
        SessionManager.requireRole(UserRole.ADMIN, UserRole.FACULTY, UserRole.STUDENT);
        if (SessionManager.hasRole(UserRole.STUDENT) && SessionManager.getCurrentStudent() != null
                && SessionManager.getCurrentStudent().getStudentId() != studentId) {
            throw new CampusFlowException("Students can only view their own results.");
        }
        return examinationService.getResultsByStudent(studentId);
    }

    public SemesterResultReport generateSemesterReport(int studentId, int semester) throws CampusFlowException {
        SessionManager.requireRole(UserRole.ADMIN, UserRole.FACULTY, UserRole.STUDENT);
        if (SessionManager.hasRole(UserRole.STUDENT) && SessionManager.getCurrentStudent() != null
                && SessionManager.getCurrentStudent().getStudentId() != studentId) {
            throw new CampusFlowException("Students can only view their own semester report.");
        }
        return examinationService.generateSemesterReport(studentId, semester);
    }

    public PerformanceSummary getOverallPerformanceSummary() throws CampusFlowException {
        SessionManager.requireRole(UserRole.ADMIN, UserRole.FACULTY);
        return examinationService.getOverallPerformanceSummary();
    }
}
