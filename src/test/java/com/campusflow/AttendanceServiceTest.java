package com.campusflow;

import com.campusflow.InMemoryTestSupport.*;
import com.campusflow.config.AppConfig;
import com.campusflow.exception.CampusFlowException;
import com.campusflow.model.*;
import com.campusflow.model.dto.AttendanceSummary;
import com.campusflow.model.enums.AttendanceStatus;
import com.campusflow.model.enums.EnrollmentStatus;
import com.campusflow.service.AttendanceService;
import com.campusflow.service.impl.AttendanceServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class AttendanceServiceTest {
    private AttendanceService attendanceService;
    private Student s1;
    private Student s2;
    private Course course;

    @BeforeEach
    void setUp() {
        InMemoryAttendanceDao attendanceDao = new InMemoryAttendanceDao();
        InMemoryCourseDao courseDao = new InMemoryCourseDao();
        InMemoryStudentDao studentDao = new InMemoryStudentDao();
        InMemoryEnrollmentDao enrollmentDao = new InMemoryEnrollmentDao();

        attendanceService = new AttendanceServiceImpl(
                attendanceDao, courseDao, studentDao, enrollmentDao, InMemoryTestSupport.NO_OP_TX);

        s1 = new Student();
        s1.setStudentCode("CF-2025-CSE-001");
        s1.setFullName("Aarav Mehta");
        s1 = studentDao.save(s1);

        s2 = new Student();
        s2.setStudentCode("CF-2025-CSE-002");
        s2.setFullName("Priya Nair");
        s2 = studentDao.save(s2);

        course = new Course();
        course.setCourseCode("CS301");
        course.setCourseName("Data Structures");
        course = courseDao.save(course);

        Enrollment e1 = new Enrollment();
        e1.setStudentId(s1.getStudentId());
        e1.setStudentCode(s1.getStudentCode());
        e1.setStudentName(s1.getFullName());
        e1.setCourseId(course.getCourseId());
        e1.setCourseCode(course.getCourseCode());
        e1.setCourseName(course.getCourseName());
        e1.setAcademicYear("2026-2027");
        e1.setStatus(EnrollmentStatus.ENROLLED);
        enrollmentDao.save(e1);

        Enrollment e2 = new Enrollment();
        e2.setStudentId(s2.getStudentId());
        e2.setStudentCode(s2.getStudentCode());
        e2.setStudentName(s2.getFullName());
        e2.setCourseId(course.getCourseId());
        e2.setCourseCode(course.getCourseCode());
        e2.setCourseName(course.getCourseName());
        e2.setAcademicYear("2026-2027");
        e2.setStatus(EnrollmentStatus.ENROLLED);
        enrollmentDao.save(e2);
    }

    @Test
    void shouldCalculatePercentagesAndFlagLowAttendance() throws CampusFlowException {
        AppConfig.setAttendanceThresholdPercent(75.0);
        LocalDate today = LocalDate.now();
        for (int i = 4; i >= 1; i--) {
            Attendance a1 = new Attendance();
            a1.setStudentId(s1.getStudentId());
            a1.setStatus(AttendanceStatus.PRESENT);

            Attendance a2 = new Attendance();
            a2.setStudentId(s2.getStudentId());
            a2.setStatus(i <= 2 ? AttendanceStatus.PRESENT : AttendanceStatus.ABSENT);

            attendanceService.markBatchAttendance(course.getCourseId(), today.minusDays(i), List.of(a1, a2), null);
        }

        List<AttendanceSummary> report = attendanceService.getCourseAttendanceReport(course.getCourseId());
        assertEquals(2, report.size());
        assertEquals(100.0, report.get(0).getAttendancePercentage());
        assertFalse(report.get(0).isBelowThreshold());

        assertEquals(50.0, report.get(1).getAttendancePercentage());
        assertTrue(report.get(1).isBelowThreshold());
        assertEquals(1, attendanceService.getLowAttendanceAlerts().size());
    }
}
