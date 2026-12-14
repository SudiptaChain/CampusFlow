package com.campusflow;

import com.campusflow.InMemoryTestSupport.*;
import com.campusflow.exception.CampusFlowException;
import com.campusflow.exception.ValidationException;
import com.campusflow.model.Course;
import com.campusflow.model.Examination;
import com.campusflow.model.Result;
import com.campusflow.model.Student;
import com.campusflow.model.dto.SemesterResultReport;
import com.campusflow.model.enums.ExamType;
import com.campusflow.model.enums.ResultStatus;
import com.campusflow.service.ExaminationService;
import com.campusflow.service.impl.ExaminationServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ExaminationServiceTest {
    private ExaminationService examService;
    private Student student;
    private Examination exam1;
    private Examination exam2;

    @BeforeEach
    void setUp() throws CampusFlowException {
        InMemoryCourseDao courseDao = new InMemoryCourseDao();
        InMemoryStudentDao studentDao = new InMemoryStudentDao();
        examService = new ExaminationServiceImpl(
                new InMemoryExaminationDao(), new InMemoryResultDao(),
                courseDao, studentDao, InMemoryTestSupport.NO_OP_TX);

        student = new Student();
        student.setStudentCode("CF-2025-CSE-001");
        student.setFullName("Aarav Mehta");
        student.setCurrentSemester(3);
        student = studentDao.save(student);

        Course c1 = new Course();
        c1.setCourseCode("CS301");
        c1.setCourseName("DSA");
        c1 = courseDao.save(c1);

        Course c2 = new Course();
        c2.setCourseCode("CS302");
        c2.setCourseName("DBMS");
        c2 = courseDao.save(c2);

        Examination e1 = new Examination();
        e1.setExamName("Final");
        e1.setExamType(ExamType.FINAL);
        e1.setCourseId(c1.getCourseId());
        e1.setSemester(3);
        e1.setAcademicYear("2026-2027");
        e1.setExamDate(LocalDate.now());
        e1.setMaxMarks(100);
        e1.setPassMarks(40);
        exam1 = examService.createExamination(e1);

        Examination e2 = new Examination();
        e2.setExamName("Final");
        e2.setExamType(ExamType.FINAL);
        e2.setCourseId(c2.getCourseId());
        e2.setSemester(3);
        e2.setAcademicYear("2026-2027");
        e2.setExamDate(LocalDate.now());
        e2.setMaxMarks(100);
        e2.setPassMarks(40);
        exam2 = examService.createExamination(e2);
    }

    @Test
    void shouldCalculateGradesSgpaAndSemesterReport() throws CampusFlowException {
        Result r1 = new Result();
        r1.setStudentId(student.getStudentId());
        r1.setMarksObtained(92); // A+ (10.0)
        examService.enterBatchResults(exam1.getExamId(), List.of(r1), null);

        Result r2 = new Result();
        r2.setStudentId(student.getStudentId());
        r2.setMarksObtained(84); // A (9.0)
        examService.enterBatchResults(exam2.getExamId(), List.of(r2), null);

        SemesterResultReport report = examService.generateSemesterReport(student.getStudentId(), 3);
        assertEquals(176.0, report.getTotalMarksObtained());
        assertEquals(200.0, report.getTotalMaxMarks());
        assertEquals(88.0, report.getOverallPercentage());
        assertEquals(9.5, report.getSgpa());
        assertEquals("A", report.getOverallGrade());
        assertEquals("PASS", report.getOverallStatus());
    }

    @Test
    void shouldMarkFailWhenBelowPassMarksAndRejectOutOfRangeMarks() throws CampusFlowException {
        Result fail = examService.evaluateResult(exam1, student.getStudentId(), 32, "", null);
        assertEquals(ResultStatus.FAIL, fail.getResultStatus());
        assertEquals("F", fail.getGrade());

        assertThrows(ValidationException.class, () ->
                examService.evaluateResult(exam1, student.getStudentId(), 105, "", null));
    }
}
