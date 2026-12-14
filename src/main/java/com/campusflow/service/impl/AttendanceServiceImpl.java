package com.campusflow.service.impl;

import com.campusflow.config.AppConfig;
import com.campusflow.config.DatabaseConfig;
import com.campusflow.config.TransactionRunner;
import com.campusflow.dao.AttendanceDao;
import com.campusflow.dao.CourseDao;
import com.campusflow.dao.EnrollmentDao;
import com.campusflow.dao.StudentDao;
import com.campusflow.exception.CampusFlowException;
import com.campusflow.exception.ResourceNotFoundException;
import com.campusflow.exception.ValidationException;
import com.campusflow.model.Attendance;
import com.campusflow.model.Course;
import com.campusflow.model.Enrollment;
import com.campusflow.model.Student;
import com.campusflow.model.dto.AttendanceSummary;
import com.campusflow.model.enums.AttendanceStatus;
import com.campusflow.model.enums.EnrollmentStatus;
import com.campusflow.service.AttendanceService;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class AttendanceServiceImpl implements AttendanceService {
    private final AttendanceDao attendanceDao;
    private final CourseDao courseDao;
    private final StudentDao studentDao;
    private final EnrollmentDao enrollmentDao;
    private final TransactionRunner transactionRunner;

    public AttendanceServiceImpl(AttendanceDao attendanceDao, CourseDao courseDao,
                                 StudentDao studentDao, EnrollmentDao enrollmentDao) {
        this(attendanceDao, courseDao, studentDao, enrollmentDao, DatabaseConfig::executeInTransaction);
    }

    public AttendanceServiceImpl(AttendanceDao attendanceDao, CourseDao courseDao,
                                 StudentDao studentDao, EnrollmentDao enrollmentDao,
                                 TransactionRunner transactionRunner) {
        this.attendanceDao = attendanceDao;
        this.courseDao = courseDao;
        this.studentDao = studentDao;
        this.enrollmentDao = enrollmentDao;
        this.transactionRunner = transactionRunner;
    }

    @Override
    public void markBatchAttendance(int courseId, LocalDate date, List<Attendance> records, Integer facultyId)
            throws CampusFlowException {
        if (date == null) {
            throw new ValidationException("Attendance date is required.");
        }
        if (date.isAfter(LocalDate.now())) {
            throw new ValidationException("Attendance cannot be marked for a future date.");
        }
        if (records == null || records.isEmpty()) {
            throw new ValidationException("No attendance records provided.");
        }
        courseDao.findById(courseId)
                .orElseThrow(() -> new ResourceNotFoundException("Course not found."));

        for (Attendance record : records) {
            if (record.getStatus() == null) {
                throw new ValidationException("Attendance status must be selected for every student.");
            }
            record.setCourseId(courseId);
            record.setAttendanceDate(date);
            record.setMarkedByFacultyId(facultyId);
        }

        transactionRunner.run(conn -> {
            attendanceDao.upsertBatch(conn, records);
            return null;
        });
    }

    @Override
    public List<Attendance> getAttendanceByCourseAndDate(int courseId, LocalDate date) throws CampusFlowException {
        if (date == null) {
            throw new ValidationException("Attendance date is required.");
        }
        return attendanceDao.findByCourseAndDate(courseId, date);
    }

    @Override
    public List<Attendance> getStudentAttendanceHistory(int studentId) throws CampusFlowException {
        return attendanceDao.findByStudent(studentId);
    }

    @Override
    public List<AttendanceSummary> getStudentAttendanceSummaries(int studentId) throws CampusFlowException {
        Student student = studentDao.findById(studentId)
                .orElseThrow(() -> new ResourceNotFoundException("Student not found."));

        List<Enrollment> enrollments = enrollmentDao.findByStudent(studentId);
        List<Attendance> history = attendanceDao.findByStudent(studentId);

        Map<Integer, List<Attendance>> byCourse = new LinkedHashMap<>();
        for (Attendance a : history) {
            byCourse.computeIfAbsent(a.getCourseId(), k -> new ArrayList<>()).add(a);
        }

        List<AttendanceSummary> summaries = new ArrayList<>();
        for (Enrollment e : enrollments) {
            if (e.getStatus() == EnrollmentStatus.DROPPED) {
                continue;
            }
            List<Attendance> entries = byCourse.getOrDefault(e.getCourseId(), List.of());
            summaries.add(buildSummary(
                    student.getStudentId(), student.getStudentCode(), student.getFullName(),
                    e.getCourseId(), e.getCourseCode(), e.getCourseName(), entries
            ));
        }

        // Include any attendance records whose course is not in active enrollments
        for (Map.Entry<Integer, List<Attendance>> entry : byCourse.entrySet()) {
            boolean alreadyIncluded = summaries.stream().anyMatch(s -> s.getCourseId() == entry.getKey());
            if (!alreadyIncluded && !entry.getValue().isEmpty()) {
                Attendance sample = entry.getValue().get(0);
                summaries.add(buildSummary(
                        student.getStudentId(), student.getStudentCode(), student.getFullName(),
                        sample.getCourseId(), sample.getCourseCode(), sample.getCourseName(), entry.getValue()
                ));
            }
        }
        return summaries;
    }

    @Override
    public List<AttendanceSummary> getCourseAttendanceReport(int courseId) throws CampusFlowException {
        Course course = courseDao.findById(courseId)
                .orElseThrow(() -> new ResourceNotFoundException("Course not found."));
        List<Enrollment> enrollments = enrollmentDao.findByCourse(courseId);
        List<Attendance> allCourseAttendance = attendanceDao.findByCourse(courseId);

        Map<Integer, List<Attendance>> byStudent = new LinkedHashMap<>();
        for (Attendance a : allCourseAttendance) {
            byStudent.computeIfAbsent(a.getStudentId(), k -> new ArrayList<>()).add(a);
        }

        List<AttendanceSummary> report = new ArrayList<>();
        for (Enrollment e : enrollments) {
            if (e.getStatus() == EnrollmentStatus.DROPPED) {
                continue;
            }
            List<Attendance> entries = byStudent.getOrDefault(e.getStudentId(), List.of());
            report.add(buildSummary(
                    e.getStudentId(), e.getStudentCode(), e.getStudentName(),
                    course.getCourseId(), course.getCourseCode(), course.getCourseName(), entries
            ));
        }
        return report;
    }

    @Override
    public List<AttendanceSummary> getLowAttendanceAlerts() throws CampusFlowException {
        List<Student> students = studentDao.findAll();
        List<AttendanceSummary> alerts = new ArrayList<>();
        for (Student s : students) {
            for (AttendanceSummary summary : getStudentAttendanceSummaries(s.getStudentId())) {
                if (summary.isBelowThreshold()) {
                    alerts.add(summary);
                }
            }
        }
        return alerts;
    }

    @Override
    public double calculateAttendancePercentage(int presentCount, int totalClasses) {
        if (totalClasses <= 0) {
            return 0.0;
        }
        double raw = (presentCount * 100.0) / totalClasses;
        return Math.round(raw * 100.0) / 100.0;
    }

    private AttendanceSummary buildSummary(int studentId, String studentCode, String studentName,
                                           int courseId, String courseCode, String courseName,
                                           List<Attendance> entries) {
        int present = 0;
        int absent = 0;
        int leave = 0;
        for (Attendance a : entries) {
            if (a.getStatus() == AttendanceStatus.PRESENT) {
                present++;
            } else if (a.getStatus() == AttendanceStatus.ABSENT) {
                absent++;
            } else if (a.getStatus() == AttendanceStatus.LEAVE) {
                leave++;
            }
        }
        int total = entries.size();
        double pct = calculateAttendancePercentage(present, total);

        AttendanceSummary summary = new AttendanceSummary();
        summary.setStudentId(studentId);
        summary.setStudentCode(studentCode);
        summary.setStudentName(studentName);
        summary.setCourseId(courseId);
        summary.setCourseCode(courseCode);
        summary.setCourseName(courseName);
        summary.setTotalClasses(total);
        summary.setPresentCount(present);
        summary.setAbsentCount(absent);
        summary.setLeaveCount(leave);
        summary.setAttendancePercentage(pct);
        summary.setBelowThreshold(total > 0 && pct < AppConfig.getAttendanceThresholdPercent());
        return summary;
    }
}
