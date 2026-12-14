package com.campusflow.service.impl;

import com.campusflow.config.AppConfig;
import com.campusflow.dao.AttendanceDao;
import com.campusflow.dao.CourseDao;
import com.campusflow.dao.DepartmentDao;
import com.campusflow.dao.FacultyDao;
import com.campusflow.dao.StudentDao;
import com.campusflow.exception.CampusFlowException;
import com.campusflow.model.Attendance;
import com.campusflow.model.Course;
import com.campusflow.model.Department;
import com.campusflow.model.Faculty;
import com.campusflow.model.Student;
import com.campusflow.model.dto.AttendanceSummary;
import com.campusflow.model.dto.DashboardSummary;
import com.campusflow.model.dto.DepartmentStat;
import com.campusflow.model.enums.AttendanceStatus;
import com.campusflow.service.AttendanceService;
import com.campusflow.service.ExaminationService;
import com.campusflow.service.FeeService;
import com.campusflow.service.ReportService;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class ReportServiceImpl implements ReportService {
    private final StudentDao studentDao;
    private final FacultyDao facultyDao;
    private final DepartmentDao departmentDao;
    private final CourseDao courseDao;
    private final AttendanceDao attendanceDao;
    private final AttendanceService attendanceService;
    private final FeeService feeService;
    private final ExaminationService examinationService;

    public ReportServiceImpl(StudentDao studentDao, FacultyDao facultyDao, DepartmentDao departmentDao,
                             CourseDao courseDao, AttendanceDao attendanceDao,
                             AttendanceService attendanceService, FeeService feeService,
                             ExaminationService examinationService) {
        this.studentDao = studentDao;
        this.facultyDao = facultyDao;
        this.departmentDao = departmentDao;
        this.courseDao = courseDao;
        this.attendanceDao = attendanceDao;
        this.attendanceService = attendanceService;
        this.feeService = feeService;
        this.examinationService = examinationService;
    }

    @Override
    public DashboardSummary getDashboardSummary() throws CampusFlowException {
        List<Student> students = studentDao.findAll();
        List<Faculty> faculty = facultyDao.findAll();
        List<Department> departments = departmentDao.findAll();
        List<Course> courses = courseDao.findAll();
        List<Attendance> attendanceRecords = attendanceDao.findAll();

        DashboardSummary summary = new DashboardSummary();
        summary.setTotalStudents(students.size());
        summary.setTotalFaculty(faculty.size());
        summary.setTotalDepartments(departments.size());
        summary.setTotalCourses(courses.size());

        // Overall attendance percentage
        long present = attendanceRecords.stream().filter(a -> a.getStatus() == AttendanceStatus.PRESENT).count();
        double overallAttendance = attendanceRecords.isEmpty()
                ? 0.0
                : Math.round(((present * 100.0) / attendanceRecords.size()) * 100.0) / 100.0;
        summary.setOverallAttendanceRate(overallAttendance);

        // Low attendance student count (unique students with at least one course below threshold)
        List<AttendanceSummary> lowAlerts = attendanceService.getLowAttendanceAlerts();
        long uniqueLowStudents = lowAlerts.stream()
                .filter(a -> a.getAttendancePercentage() < AppConfig.getAttendanceThresholdPercent())
                .map(AttendanceSummary::getStudentId)
                .distinct()
                .count();
        summary.setLowAttendanceStudentsCount((int) uniqueLowStudents);

        // Department-wise distribution
        Map<Integer, DepartmentStat> statMap = new LinkedHashMap<>();
        for (Department d : departments) {
            DepartmentStat ds = new DepartmentStat();
            ds.setDepartmentId(d.getDepartmentId());
            ds.setDepartmentCode(d.getDepartmentCode());
            ds.setDepartmentName(d.getDepartmentName());
            statMap.put(d.getDepartmentId(), ds);
        }
        for (Student s : students) {
            DepartmentStat ds = statMap.get(s.getDepartmentId());
            if (ds != null) {
                ds.setStudentCount(ds.getStudentCount() + 1);
            }
        }
        for (Faculty f : faculty) {
            DepartmentStat ds = statMap.get(f.getDepartmentId());
            if (ds != null) {
                ds.setFacultyCount(ds.getFacultyCount() + 1);
            }
        }
        for (Course c : courses) {
            DepartmentStat ds = statMap.get(c.getDepartmentId());
            if (ds != null) {
                ds.setCourseCount(ds.getCourseCount() + 1);
            }
        }

        summary.setDepartmentStats(new ArrayList<>(statMap.values()));
        summary.setFeeSummary(feeService.getOverallFeeSummary());
        summary.setPerformanceSummary(examinationService.getOverallPerformanceSummary());
        return summary;
    }
}
