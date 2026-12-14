package com.campusflow.service.impl;

import com.campusflow.config.AppConfig;
import com.campusflow.config.DatabaseConfig;
import com.campusflow.config.TransactionRunner;
import com.campusflow.dao.CourseDao;
import com.campusflow.dao.ExaminationDao;
import com.campusflow.dao.ResultDao;
import com.campusflow.dao.StudentDao;
import com.campusflow.exception.CampusFlowException;
import com.campusflow.exception.DuplicateRecordException;
import com.campusflow.exception.ResourceNotFoundException;
import com.campusflow.exception.ValidationException;
import com.campusflow.model.Course;
import com.campusflow.model.Examination;
import com.campusflow.model.Result;
import com.campusflow.model.Student;
import com.campusflow.model.dto.GradingRule;
import com.campusflow.model.dto.PerformanceSummary;
import com.campusflow.model.dto.SemesterResultReport;
import com.campusflow.model.enums.ResultStatus;
import com.campusflow.service.ExaminationService;
import com.campusflow.util.ValidationUtil;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class ExaminationServiceImpl implements ExaminationService {
    private final ExaminationDao examinationDao;
    private final ResultDao resultDao;
    private final CourseDao courseDao;
    private final StudentDao studentDao;
    private final TransactionRunner transactionRunner;

    public ExaminationServiceImpl(ExaminationDao examinationDao, ResultDao resultDao,
                                  CourseDao courseDao, StudentDao studentDao) {
        this(examinationDao, resultDao, courseDao, studentDao, DatabaseConfig::executeInTransaction);
    }

    public ExaminationServiceImpl(ExaminationDao examinationDao, ResultDao resultDao,
                                  CourseDao courseDao, StudentDao studentDao,
                                  TransactionRunner transactionRunner) {
        this.examinationDao = examinationDao;
        this.resultDao = resultDao;
        this.courseDao = courseDao;
        this.studentDao = studentDao;
        this.transactionRunner = transactionRunner;
    }

    @Override
    public Examination createExamination(Examination exam) throws CampusFlowException {
        validateExam(exam);
        Course course = courseDao.findById(exam.getCourseId())
                .orElseThrow(() -> new ResourceNotFoundException("Course not found."));

        if (examinationDao.findByNameCourseYear(exam.getExamName(), exam.getCourseId(), exam.getAcademicYear()).isPresent()) {
            throw new DuplicateRecordException("Examination '" + exam.getExamName()
                    + "' already exists for " + course.getCourseCode() + " in " + exam.getAcademicYear() + ".");
        }

        exam.setCourseCode(course.getCourseCode());
        exam.setCourseName(course.getCourseName());
        return examinationDao.save(exam);
    }

    @Override
    public Examination updateExamination(Examination exam) throws CampusFlowException {
        validateExam(exam);
        examinationDao.findById(exam.getExamId())
                .orElseThrow(() -> new ResourceNotFoundException("Examination not found."));

        Optional<Examination> dup = examinationDao.findByNameCourseYear(
                exam.getExamName(), exam.getCourseId(), exam.getAcademicYear());
        if (dup.isPresent() && dup.get().getExamId() != exam.getExamId()) {
            throw new DuplicateRecordException("Another examination with the same name, course, and academic year exists.");
        }

        examinationDao.update(exam);
        return exam;
    }

    @Override
    public void deleteExamination(int examId) throws CampusFlowException {
        examinationDao.findById(examId)
                .orElseThrow(() -> new ResourceNotFoundException("Examination not found."));
        examinationDao.deleteById(examId);
    }

    @Override
    public List<Examination> getAllExaminations() throws CampusFlowException {
        return examinationDao.findAll();
    }

    @Override
    public List<Examination> getExaminationsByCourse(int courseId) throws CampusFlowException {
        return examinationDao.findByCourse(courseId);
    }

    @Override
    public void enterBatchResults(int examId, List<Result> results, Integer facultyId) throws CampusFlowException {
        Examination exam = examinationDao.findById(examId)
                .orElseThrow(() -> new ResourceNotFoundException("Examination not found."));
        if (results == null || results.isEmpty()) {
            throw new ValidationException("No student marks provided.");
        }

        List<Result> evaluated = new ArrayList<>();
        for (Result raw : results) {
            evaluated.add(evaluateResult(exam, raw.getStudentId(), raw.getMarksObtained(), raw.getRemarks(), facultyId));
        }

        transactionRunner.run(conn -> {
            resultDao.upsertBatch(conn, evaluated);
            return null;
        });
    }

    @Override
    public Result evaluateResult(Examination exam, int studentId, double marksObtained, String remarks, Integer facultyId)
            throws CampusFlowException {
        if (exam == null) {
            throw new ValidationException("Examination details are required.");
        }
        ValidationUtil.validateMarks(marksObtained, exam.getMaxMarks());

        double percentage = Math.round(((marksObtained / exam.getMaxMarks()) * 100.0) * 100.0) / 100.0;
        GradingRule rule = determineGrade(percentage);
        ResultStatus status = (marksObtained >= exam.getPassMarks() && !"F".equalsIgnoreCase(rule.getGrade()))
                ? ResultStatus.PASS
                : ResultStatus.FAIL;

        Result result = new Result();
        result.setExamId(exam.getExamId());
        result.setExamName(exam.getExamName());
        result.setCourseId(exam.getCourseId());
        result.setCourseCode(exam.getCourseCode());
        result.setCourseName(exam.getCourseName());
        result.setSemester(exam.getSemester());
        result.setMaxMarks(exam.getMaxMarks());
        result.setPassMarks(exam.getPassMarks());
        result.setStudentId(studentId);
        result.setMarksObtained(marksObtained);
        result.setPercentage(percentage);
        result.setGrade(rule.getGrade());
        result.setGradePoints(rule.getGradePoints());
        result.setResultStatus(status);
        result.setRemarks(remarks);
        result.setEnteredByFacultyId(facultyId);
        return result;
    }

    @Override
    public List<Result> getResultsByExam(int examId) throws CampusFlowException {
        return resultDao.findByExam(examId);
    }

    @Override
    public List<Result> getResultsByStudent(int studentId) throws CampusFlowException {
        return resultDao.findByStudent(studentId);
    }

    @Override
    public SemesterResultReport generateSemesterReport(int studentId, int semester) throws CampusFlowException {
        ValidationUtil.validateSemester(semester);
        Student student = studentDao.findById(studentId)
                .orElseThrow(() -> new ResourceNotFoundException("Student not found."));

        List<Result> allResults = resultDao.findByStudent(studentId);
        List<Result> semesterResults = new ArrayList<>();
        for (Result r : allResults) {
            if (r.getSemester() == semester) {
                semesterResults.add(r);
            }
        }

        double totalObtained = 0;
        double totalMax = 0;
        double sumGradePoints = 0;
        boolean allPassed = !semesterResults.isEmpty();

        for (Result r : semesterResults) {
            totalObtained += r.getMarksObtained();
            totalMax += r.getMaxMarks();
            sumGradePoints += r.getGradePoints();
            if (r.getResultStatus() == ResultStatus.FAIL) {
                allPassed = false;
            }
        }

        double overallPct = totalMax > 0 ? Math.round(((totalObtained / totalMax) * 100.0) * 100.0) / 100.0 : 0.0;
        double sgpa = semesterResults.isEmpty() ? 0.0 : Math.round((sumGradePoints / semesterResults.size()) * 100.0) / 100.0;
        GradingRule overallRule = determineGrade(overallPct);

        SemesterResultReport report = new SemesterResultReport();
        report.setStudentId(student.getStudentId());
        report.setStudentCode(student.getStudentCode());
        report.setStudentName(student.getFullName());
        report.setSemester(semester);
        report.setResults(semesterResults);
        report.setTotalMarksObtained(totalObtained);
        report.setTotalMaxMarks(totalMax);
        report.setOverallPercentage(overallPct);
        report.setSgpa(sgpa);
        report.setOverallGrade(semesterResults.isEmpty() ? "-" : overallRule.getGrade());
        report.setOverallStatus(semesterResults.isEmpty() ? "NO RESULTS" : (allPassed ? "PASS" : "FAIL"));
        return report;
    }

    @Override
    public PerformanceSummary getOverallPerformanceSummary() throws CampusFlowException {
        List<Result> results = resultDao.findAll();
        PerformanceSummary summary = new PerformanceSummary();
        if (results.isEmpty()) {
            return summary;
        }

        int passCount = 0;
        int failCount = 0;
        double sumPct = 0;
        double highestPct = 0;

        for (Result r : results) {
            if (r.getResultStatus() == ResultStatus.PASS) {
                passCount++;
            } else {
                failCount++;
            }
            sumPct += r.getPercentage();
            if (r.getPercentage() > highestPct) {
                highestPct = r.getPercentage();
            }
        }

        summary.setTotalResults(results.size());
        summary.setPassCount(passCount);
        summary.setFailCount(failCount);
        summary.setPassPercentage(Math.round(((passCount * 100.0) / results.size()) * 100.0) / 100.0);
        summary.setAveragePercentage(Math.round((sumPct / results.size()) * 100.0) / 100.0);
        summary.setHighestPercentage(highestPct);
        return summary;
    }

    @Override
    public GradingRule determineGrade(double percentage) {
        List<GradingRule> rules = AppConfig.getGradingRules();
        for (GradingRule rule : rules) {
            if (percentage >= rule.getMinPercentage()) {
                return rule;
            }
        }
        return new GradingRule(0.0, "F", 0.0);
    }

    private void validateExam(Examination exam) throws CampusFlowException {
        if (exam == null) {
            throw new ValidationException("Examination details cannot be null.");
        }
        exam.setExamName(ValidationUtil.requireNonEmpty(exam.getExamName(), "Examination name"));
        if (exam.getExamType() == null) {
            throw new ValidationException("Examination type is required.");
        }
        ValidationUtil.validateSemester(exam.getSemester());
        exam.setAcademicYear(ValidationUtil.requireNonEmpty(exam.getAcademicYear(), "Academic year"));
        if (exam.getExamDate() == null) {
            throw new ValidationException("Examination date is required.");
        }
        if (exam.getMaxMarks() <= 0) {
            throw new ValidationException("Maximum marks must be positive.");
        }
        if (exam.getPassMarks() < 0 || exam.getPassMarks() > exam.getMaxMarks()) {
            throw new ValidationException("Pass marks must be between 0 and maximum marks.");
        }
    }
}
