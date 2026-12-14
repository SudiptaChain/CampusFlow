package com.campusflow.controller;

import com.campusflow.dao.*;
import com.campusflow.dao.impl.*;
import com.campusflow.service.*;
import com.campusflow.service.impl.*;

/**
 * Application-level composition root wiring DAOs, Services, and Controllers cleanly.
 */
public class ApplicationContext {
    private final UserDao userDao;
    private final DepartmentDao departmentDao;
    private final StudentDao studentDao;
    private final FacultyDao facultyDao;
    private final CourseDao courseDao;
    private final EnrollmentDao enrollmentDao;
    private final AttendanceDao attendanceDao;
    private final FeeStructureDao feeStructureDao;
    private final FeePaymentDao feePaymentDao;
    private final ExaminationDao examinationDao;
    private final ResultDao resultDao;
    private final NoticeDao noticeDao;

    private final AuthService authService;
    private final DepartmentService departmentService;
    private final StudentService studentService;
    private final FacultyService facultyService;
    private final CourseService courseService;
    private final AttendanceService attendanceService;
    private final FeeService feeService;
    private final ExaminationService examinationService;
    private final NoticeService noticeService;
    private final ReportService reportService;

    private final AuthController authController;
    private final DepartmentController departmentController;
    private final StudentController studentController;
    private final FacultyController facultyController;
    private final CourseController courseController;
    private final AttendanceController attendanceController;
    private final FeeController feeController;
    private final ExamController examController;
    private final NoticeController noticeController;
    private final ReportController reportController;

    public ApplicationContext() {
        this.userDao = new JdbcUserDao();
        this.departmentDao = new JdbcDepartmentDao();
        this.studentDao = new JdbcStudentDao();
        this.facultyDao = new JdbcFacultyDao();
        this.courseDao = new JdbcCourseDao();
        this.enrollmentDao = new JdbcEnrollmentDao();
        this.attendanceDao = new JdbcAttendanceDao();
        this.feeStructureDao = new JdbcFeeStructureDao();
        this.feePaymentDao = new JdbcFeePaymentDao();
        this.examinationDao = new JdbcExaminationDao();
        this.resultDao = new JdbcResultDao();
        this.noticeDao = new JdbcNoticeDao();

        this.authService = new AuthServiceImpl(userDao, studentDao, facultyDao);
        this.departmentService = new DepartmentServiceImpl(departmentDao);
        this.studentService = new StudentServiceImpl(studentDao, userDao, departmentDao);
        this.facultyService = new FacultyServiceImpl(facultyDao, userDao, departmentDao);
        this.courseService = new CourseServiceImpl(courseDao, departmentDao, facultyDao, studentDao, enrollmentDao);
        this.attendanceService = new AttendanceServiceImpl(attendanceDao, courseDao, studentDao, enrollmentDao);
        this.feeService = new FeeServiceImpl(feeStructureDao, feePaymentDao, studentDao, departmentDao);
        this.examinationService = new ExaminationServiceImpl(examinationDao, resultDao, courseDao, studentDao);
        this.noticeService = new NoticeServiceImpl(noticeDao);
        this.reportService = new ReportServiceImpl(studentDao, facultyDao, departmentDao, courseDao, attendanceDao,
                attendanceService, feeService, examinationService);

        this.authController = new AuthController(authService);
        this.departmentController = new DepartmentController(departmentService);
        this.studentController = new StudentController(studentService);
        this.facultyController = new FacultyController(facultyService);
        this.courseController = new CourseController(courseService);
        this.attendanceController = new AttendanceController(attendanceService);
        this.feeController = new FeeController(feeService);
        this.examController = new ExamController(examinationService);
        this.noticeController = new NoticeController(noticeService);
        this.reportController = new ReportController(reportService);
    }

    public UserDao getUserDao() { return userDao; }
    public AuthService getAuthService() { return authService; }
    public DepartmentService getDepartmentService() { return departmentService; }
    public StudentService getStudentService() { return studentService; }
    public FacultyService getFacultyService() { return facultyService; }
    public CourseService getCourseService() { return courseService; }
    public AttendanceService getAttendanceService() { return attendanceService; }
    public FeeService getFeeService() { return feeService; }
    public ExaminationService getExaminationService() { return examinationService; }
    public NoticeService getNoticeService() { return noticeService; }
    public ReportService getReportService() { return reportService; }

    public AuthController getAuthController() { return authController; }
    public DepartmentController getDepartmentController() { return departmentController; }
    public StudentController getStudentController() { return studentController; }
    public FacultyController getFacultyController() { return facultyController; }
    public CourseController getCourseController() { return courseController; }
    public AttendanceController getAttendanceController() { return attendanceController; }
    public FeeController getFeeController() { return feeController; }
    public ExamController getExamController() { return examController; }
    public NoticeController getNoticeController() { return noticeController; }
    public ReportController getReportController() { return reportController; }
}
