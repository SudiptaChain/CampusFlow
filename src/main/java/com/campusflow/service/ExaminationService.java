package com.campusflow.service;

import com.campusflow.exception.CampusFlowException;
import com.campusflow.model.Examination;
import com.campusflow.model.Result;
import com.campusflow.model.dto.GradingRule;
import com.campusflow.model.dto.PerformanceSummary;
import com.campusflow.model.dto.SemesterResultReport;

import java.util.List;

public interface ExaminationService {
    Examination createExamination(Examination examination) throws CampusFlowException;

    Examination updateExamination(Examination examination) throws CampusFlowException;

    void deleteExamination(int examId) throws CampusFlowException;

    List<Examination> getAllExaminations() throws CampusFlowException;

    List<Examination> getExaminationsByCourse(int courseId) throws CampusFlowException;

    void enterBatchResults(int examId, List<Result> results, Integer facultyId) throws CampusFlowException;

    Result evaluateResult(Examination exam, int studentId, double marksObtained, String remarks, Integer facultyId)
            throws CampusFlowException;

    List<Result> getResultsByExam(int examId) throws CampusFlowException;

    List<Result> getResultsByStudent(int studentId) throws CampusFlowException;

    SemesterResultReport generateSemesterReport(int studentId, int semester) throws CampusFlowException;

    PerformanceSummary getOverallPerformanceSummary() throws CampusFlowException;

    GradingRule determineGrade(double percentage);
}
