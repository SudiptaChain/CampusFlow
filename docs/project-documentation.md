# CampusFlow – Project Documentation

## 1. Project Abstract

**CampusFlow – Smart Campus Management System** is a desktop academic administration suite developed in Java 17 using Java Swing, JDBC, and MySQL. Designed around a clean six-layer MVC/Service/DAO architecture, CampusFlow unifies student lifecycle management, faculty assignment, course enrollments, daily attendance tracking, semester fee management, examination grading, notice distribution, and visual analytics. The system enforces BCrypt password hashing, parameterized SQL queries, input validation, and strict role-based access control across Administrator, Faculty, and Student portals.

## 2. Use Case Descriptions

### UC-01: Secure User Authentication
- **Actors:** Administrator, Faculty, Student
- **Flow:** User enters username and password on `LoginFrame`. `AuthServiceImpl` retrieves the user record, verifies account active status, checks the password against the stored BCrypt hash, records `last_login`, loads any linked `Student` or `Faculty` profile into `SessionManager`, and opens the role-appropriate `MainDashboardFrame`.

### UC-02: Student Registration & Management
- **Actor:** Administrator
- **Flow:** Admin opens `StudentManagementPanel`, enters student details (or leaves Student ID blank for automatic generation `CF-YYYY-DEPT-NNN`), provides login username and initial password, and submits. `StudentServiceImpl` validates email/phone/semester/DOB, checks for duplicate IDs/emails/usernames, and atomically creates both the `users` and `students` records.

### UC-03: Course Creation & Student Enrollment
- **Actor:** Administrator
- **Flow:** Admin creates a course under a department and semester, assigns a faculty member, and opens the **Manage Enrollments** dialog to enroll students for the active academic year while preventing duplicate enrollments.

### UC-04: Daily Attendance Marking & Low-Attendance Alerts
- **Actors:** Faculty, Administrator
- **Flow:** User selects a course and date in `AttendanceManagementPanel`, loads enrolled students, marks `PRESENT`, `ABSENT`, or `LEAVE` (or clicks **Mark All Present**), and saves the batch. Attendance percentages are computed per course, and students falling below the configurable threshold (default 75%) are highlighted in red and listed in **Low Attendance Alerts**.

### UC-05: Fee Structure Definition & Payment Receipt Generation
- **Actor:** Administrator (recording), Student (viewing)
- **Flow:** Admin defines semester fee components (`tuition + lab + library + exam + other`) and due date. When recording a payment, the system prevents overpayment, calculates remaining balance, assigns `PAID`, `PARTIAL`, or `OVERDUE` status, generates unique `RCP-...` and `TXN-...` references, and displays a formatted official receipt.

### UC-06: Examination Scheduling, Marks Entry & Semester Report
- **Actors:** Faculty, Administrator, Student (viewing)
- **Flow:** Staff creates an examination (`MID_TERM`, `FINAL`, etc.), loads enrolled students, enters marks, and saves. `ExaminationServiceImpl` validates marks against `max_marks`, computes percentage, matches configurable `GradingRule` entries, assigns `PASS`/`FAIL`, and aggregates semester SGPA reports.

### UC-07: Campus Notice Publishing
- **Actor:** Administrator (publishing), All Roles (reading)
- **Flow:** Admin publishes an announcement with category, target role (`ALL`, `ADMIN`, `FACULTY`, `STUDENT`), publish/expiry dates, and an optional Important flag. Active announcements appear immediately on role dashboards and the Notice Board.

### UC-08: Analytics & Reporting
- **Actors:** Administrator, Faculty
- **Flow:** `ReportServiceImpl` aggregates student/faculty/course counts, department distributions, attendance averages, fee collection/pending totals, and exam pass/fail rates, rendering JFreeChart bar and pie charts alongside drill-down tables.

## 3. Testing Documentation

Unit tests reside under `src/test/java/com/campusflow/` using **JUnit 5** and deterministic in-memory DAO implementations (`InMemoryTestSupport`) so all business rules run quickly without requiring a live MySQL instance:

| Test Class | Coverage |
| :--- | :--- |
| `AuthServiceTest` | BCrypt hash verification, valid/invalid login, deactivated account rejection, password change |
| `StudentServiceTest` | Unique student ID auto-generation, duplicate student ID rejection, student record updates |
| `AttendanceServiceTest` | Attendance percentage calculation and configurable threshold alert flagging |
| `FeeServiceTest` | Fee structure totals, partial/full payment status transitions, overpayment rejection, receipt formatting |
| `ExaminationServiceTest` | Percentage/grade/SGPA calculation, semester report aggregation, fail detection, marks bounds validation |
| `ValidationUtilTest` | Email, phone, code, semester, positive amount, marks range, and date range validation |

### Running Tests
```bash
mvn test
```

### Verifying Each Module Manually
1. **Authentication:** Log in as `admin`, `faculty1`, and `student1` via `LoginFrame`; verify invalid passwords show an error dialog and each role sees only its permitted sidebar tabs.
2. **Students & Faculty:** Add a student with blank ID (verify `CF-YYYY-DEPT-NNN` generation), attempt duplicate ID/email (verify error), edit details, and test delete confirmation.
3. **Courses & Enrollments:** Create a course, assign faculty, enroll a student, and confirm duplicate enrollment is blocked.
4. **Attendance:** Mark daily attendance for a course, generate the Course Attendance Report, adjust the threshold spinner, and confirm low-attendance rows highlight in red.
5. **Fees:** Define a fee structure, record a partial payment, verify `PARTIAL` status and pending balance, then pay the remainder and verify `PAID` status and receipt dialog.
6. **Exams & Results:** Create an exam, enter marks for enrolled students, verify auto-calculated grades/pass-fail, and generate the Semester Result Report.
7. **Notices & Analytics:** Publish an important notice and confirm it appears on the overview dashboard; inspect charts in **Reports & Analytics**.
