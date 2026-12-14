package com.campusflow.config;

import com.campusflow.controller.ApplicationContext;
import com.campusflow.dao.UserDao;
import com.campusflow.model.Attendance;
import com.campusflow.model.Course;
import com.campusflow.model.Department;
import com.campusflow.model.Examination;
import com.campusflow.model.Faculty;
import com.campusflow.model.FeeStructure;
import com.campusflow.model.Notice;
import com.campusflow.model.Result;
import com.campusflow.model.Student;
import com.campusflow.model.enums.AttendanceStatus;
import com.campusflow.model.enums.ExamType;
import com.campusflow.model.enums.FacultyStatus;
import com.campusflow.model.enums.Gender;
import com.campusflow.model.enums.NoticeCategory;
import com.campusflow.model.enums.NoticeTargetRole;
import com.campusflow.model.enums.PaymentMode;
import com.campusflow.model.enums.StudentStatus;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Populates realistic sample records (with BCrypt-hashed credentials) on first run
 * when the database users table is empty.
 */
public final class SampleDataSeeder {
    private SampleDataSeeder() {
    }

    public static void seedIfEmpty(ApplicationContext ctx) {
        try {
            UserDao userDao = ctx.getUserDao();
            if (userDao.countAll() > 0) {
                return;
            }

            // 1. Ensure default departments exist
            List<Department> departments = ctx.getDepartmentService().getAllDepartments();
            Department cse = findOrCreateDept(ctx, departments, "CSE", "Computer Science and Engineering", "Dr. Ananya Sharma");
            Department ece = findOrCreateDept(ctx, departments, "ECE", "Electronics and Communication Engineering", "Dr. Rajesh Iyer");
            findOrCreateDept(ctx, departments, "ME", "Mechanical Engineering", "Dr. Vikram Patel");
            findOrCreateDept(ctx, departments, "BBA", "Business Administration", "Prof. Meera Nair");

            // 2. Create Admin user
            var admin = ctx.getAuthService().createAdminUser(
                    "admin", "Admin@123", "System Administrator", "admin@campusflow.edu");

            // 3. Register Faculty
            Faculty f1 = new Faculty();
            f1.setDepartmentId(cse.getDepartmentId());
            f1.setFullName("Dr. Ananya Sharma");
            f1.setEmail("ananya.sharma@campusflow.edu");
            f1.setPhone("+91-9876501101");
            f1.setDesignation("Professor & HOD");
            f1.setQualification("Ph.D. Computer Science");
            f1.setSpecialization("Algorithms & Distributed Systems");
            f1.setJoiningDate(LocalDate.of(2020, 7, 15));
            f1.setStatus(FacultyStatus.ACTIVE);
            f1 = ctx.getFacultyService().registerFaculty(f1, "faculty1", "Faculty@123");

            Faculty f2 = new Faculty();
            f2.setDepartmentId(ece.getDepartmentId());
            f2.setFullName("Dr. Rajesh Iyer");
            f2.setEmail("rajesh.iyer@campusflow.edu");
            f2.setPhone("+91-9876501102");
            f2.setDesignation("Associate Professor");
            f2.setQualification("Ph.D. Electronics");
            f2.setSpecialization("Embedded Systems & IoT");
            f2.setJoiningDate(LocalDate.of(2021, 8, 1));
            f2.setStatus(FacultyStatus.ACTIVE);
            f2 = ctx.getFacultyService().registerFaculty(f2, "faculty2", "Faculty@123");

            // 4. Register Students
            Student s1 = new Student();
            s1.setDepartmentId(cse.getDepartmentId());
            s1.setFullName("Aarav Mehta");
            s1.setEmail("aarav.mehta@campusflow.edu");
            s1.setPhone("+91-9811100001");
            s1.setDateOfBirth(LocalDate.of(2005, 4, 12));
            s1.setGender(Gender.MALE);
            s1.setAddress("Sector 14, Bengaluru");
            s1.setCurrentSemester(3);
            s1.setAdmissionYear(2025);
            s1.setStatus(StudentStatus.ACTIVE);
            s1 = ctx.getStudentService().registerStudent(s1, "student1", "Student@123");

            Student s2 = new Student();
            s2.setDepartmentId(cse.getDepartmentId());
            s2.setFullName("Priya Nair");
            s2.setEmail("priya.nair@campusflow.edu");
            s2.setPhone("+91-9811100002");
            s2.setDateOfBirth(LocalDate.of(2005, 9, 24));
            s2.setGender(Gender.FEMALE);
            s2.setAddress("MG Road, Kochi");
            s2.setCurrentSemester(3);
            s2.setAdmissionYear(2025);
            s2.setStatus(StudentStatus.ACTIVE);
            s2 = ctx.getStudentService().registerStudent(s2, "student2", "Student@123");

            Student s3 = new Student();
            s3.setDepartmentId(ece.getDepartmentId());
            s3.setFullName("Rohan Verma");
            s3.setEmail("rohan.verma@campusflow.edu");
            s3.setPhone("+91-9811100003");
            s3.setDateOfBirth(LocalDate.of(2005, 1, 18));
            s3.setGender(Gender.MALE);
            s3.setAddress("Kothrud, Pune");
            s3.setCurrentSemester(3);
            s3.setAdmissionYear(2025);
            s3.setStatus(StudentStatus.ACTIVE);
            s3 = ctx.getStudentService().registerStudent(s3, "student3", "Student@123");

            // 5. Create Courses
            Course c1 = new Course();
            c1.setCourseCode("CS301");
            c1.setCourseName("Data Structures and Algorithms");
            c1.setDepartmentId(cse.getDepartmentId());
            c1.setFacultyId(f1.getFacultyId());
            c1.setSemester(3);
            c1.setCredits(4);
            c1.setMaxMarks(100);
            c1.setPassMarks(40);
            c1.setDescription("Core algorithms, trees, graphs, and complexity analysis.");
            c1 = ctx.getCourseService().createCourse(c1);

            Course c2 = new Course();
            c2.setCourseCode("CS302");
            c2.setCourseName("Database Management Systems");
            c2.setDepartmentId(cse.getDepartmentId());
            c2.setFacultyId(f1.getFacultyId());
            c2.setSemester(3);
            c2.setCredits(4);
            c2.setMaxMarks(100);
            c2.setPassMarks(40);
            c2.setDescription("Relational design, SQL, transactions, and indexing.");
            c2 = ctx.getCourseService().createCourse(c2);

            Course c3 = new Course();
            c3.setCourseCode("EC301");
            c3.setCourseName("Digital Signal Processing");
            c3.setDepartmentId(ece.getDepartmentId());
            c3.setFacultyId(f2.getFacultyId());
            c3.setSemester(3);
            c3.setCredits(4);
            c3.setMaxMarks(100);
            c3.setPassMarks(40);
            c3.setDescription("Discrete-time signals, FFT, and digital filters.");
            c3 = ctx.getCourseService().createCourse(c3);

            // 6. Enrollments
            String year = AppConfig.getCurrentAcademicYear();
            ctx.getCourseService().enrollStudent(s1.getStudentId(), c1.getCourseId(), year);
            ctx.getCourseService().enrollStudent(s1.getStudentId(), c2.getCourseId(), year);
            ctx.getCourseService().enrollStudent(s2.getStudentId(), c1.getCourseId(), year);
            ctx.getCourseService().enrollStudent(s2.getStudentId(), c2.getCourseId(), year);
            ctx.getCourseService().enrollStudent(s3.getStudentId(), c3.getCourseId(), year);

            // 7. Attendance (s1 has 100%, s2 has 50% -> below 75% threshold)
            LocalDate today = LocalDate.now();
            for (int dayOffset = 4; dayOffset >= 1; dayOffset--) {
                Attendance a1 = new Attendance();
                a1.setStudentId(s1.getStudentId());
                a1.setStatus(AttendanceStatus.PRESENT);
                Attendance a2 = new Attendance();
                a2.setStudentId(s2.getStudentId());
                a2.setStatus(dayOffset % 2 == 0 ? AttendanceStatus.PRESENT : AttendanceStatus.ABSENT);
                ctx.getAttendanceService().markBatchAttendance(
                        c1.getCourseId(), today.minusDays(dayOffset), List.of(a1, a2), f1.getFacultyId());
            }

            // 8. Fee Structures & Payments
            FeeStructure fsCse = new FeeStructure();
            fsCse.setDepartmentId(cse.getDepartmentId());
            fsCse.setSemester(3);
            fsCse.setAcademicYear(year);
            fsCse.setTuitionFee(new BigDecimal("45000.00"));
            fsCse.setLabFee(new BigDecimal("6000.00"));
            fsCse.setLibraryFee(new BigDecimal("2500.00"));
            fsCse.setExamFee(new BigDecimal("2000.00"));
            fsCse.setOtherFee(new BigDecimal("1500.00"));
            fsCse.setDueDate(today.plusDays(30));
            fsCse = ctx.getFeeService().saveFeeStructure(fsCse);

            FeeStructure fsEce = new FeeStructure();
            fsEce.setDepartmentId(ece.getDepartmentId());
            fsEce.setSemester(3);
            fsEce.setAcademicYear(year);
            fsEce.setTuitionFee(new BigDecimal("44000.00"));
            fsEce.setLabFee(new BigDecimal("7000.00"));
            fsEce.setLibraryFee(new BigDecimal("2500.00"));
            fsEce.setExamFee(new BigDecimal("2000.00"));
            fsEce.setOtherFee(new BigDecimal("1500.00"));
            fsEce.setDueDate(today.minusDays(5)); // Overdue sample
            fsEce = ctx.getFeeService().saveFeeStructure(fsEce);

            ctx.getFeeService().recordPayment(
                    s1.getStudentId(), fsCse.getFeeStructureId(), fsCse.getTotalAmount(),
                    today.minusDays(2), PaymentMode.BANK_TRANSFER, "TXN-DEMO-001", "Full semester fee", admin.getUserId());
            ctx.getFeeService().recordPayment(
                    s2.getStudentId(), fsCse.getFeeStructureId(), new BigDecimal("30000.00"),
                    today.minusDays(1), PaymentMode.CARD_COUNTER, "TXN-DEMO-002", "First installment", admin.getUserId());

            // 9. Examinations & Results
            Examination ex1 = new Examination();
            ex1.setExamName("Mid-Term Examination");
            ex1.setExamType(ExamType.MID_TERM);
            ex1.setCourseId(c1.getCourseId());
            ex1.setSemester(3);
            ex1.setAcademicYear(year);
            ex1.setExamDate(today.minusDays(10));
            ex1.setMaxMarks(100);
            ex1.setPassMarks(40);
            ex1 = ctx.getExaminationService().createExamination(ex1);

            Result r1 = new Result();
            r1.setStudentId(s1.getStudentId());
            r1.setMarksObtained(88);
            r1.setRemarks("Consistent performance");

            Result r2 = new Result();
            r2.setStudentId(s2.getStudentId());
            r2.setMarksObtained(74);
            r2.setRemarks("Good analytical skills");

            ctx.getExaminationService().enterBatchResults(ex1.getExamId(), List.of(r1, r2), f1.getFacultyId());

            // 10. Notices
            Notice n1 = new Notice();
            n1.setTitle("Semester 3 Mid-Term Results Published");
            n1.setContent("Students can now review their Mid-Term examination grades and SGPA summaries in the Examination Results tab.");
            n1.setCategory(NoticeCategory.EXAMINATION);
            n1.setTargetRole(NoticeTargetRole.ALL);
            n1.setPublishDate(today.minusDays(2));
            n1.setExpiryDate(today.plusDays(45));
            n1.setImportant(true);
            n1.setPublishedByUserId(admin.getUserId());
            ctx.getNoticeService().publishNotice(n1);

            Notice n2 = new Notice();
            n2.setTitle("Minimum 75% Attendance Reminder");
            n2.setContent("All students are advised to maintain at least 75% attendance across registered courses to qualify for End-Semester examinations.");
            n2.setCategory(NoticeCategory.ACADEMIC);
            n2.setTargetRole(NoticeTargetRole.STUDENT);
            n2.setPublishDate(today.minusDays(1));
            n2.setExpiryDate(today.plusDays(60));
            n2.setImportant(true);
            n2.setPublishedByUserId(admin.getUserId());
            ctx.getNoticeService().publishNotice(n2);

        } catch (Exception ignored) {
            // Seeding is best-effort on first run; database errors will surface on login if DB is misconfigured.
        }
    }

    private static Department findOrCreateDept(ApplicationContext ctx, List<Department> existing,
                                               String code, String name, String hod) throws Exception {
        for (Department d : existing) {
            if (code.equalsIgnoreCase(d.getDepartmentCode())) {
                return d;
            }
        }
        Department d = new Department();
        d.setDepartmentCode(code);
        d.setDepartmentName(name);
        d.setHeadOfDepartment(hod);
        d.setDescription(name + " Department");
        return ctx.getDepartmentService().createDepartment(d);
    }
}
