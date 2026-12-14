-- ============================================================================
-- CampusFlow - Smart Campus Management System
-- MySQL Database Schema & Initial Reference Data
-- Database Name: campusflow_db
-- ============================================================================

CREATE DATABASE IF NOT EXISTS campusflow_db
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE campusflow_db;

-- Drop tables in reverse dependency order for clean re-initialization
DROP TABLE IF EXISTS results;
DROP TABLE IF EXISTS examinations;
DROP TABLE IF EXISTS fee_payments;
DROP TABLE IF EXISTS fee_structures;
DROP TABLE IF EXISTS attendance;
DROP TABLE IF EXISTS enrollments;
DROP TABLE IF EXISTS courses;
DROP TABLE IF EXISTS notices;
DROP TABLE IF EXISTS students;
DROP TABLE IF EXISTS faculty;
DROP TABLE IF EXISTS departments;
DROP TABLE IF EXISTS users;

-- ============================================================================
-- 1. USERS TABLE
-- Stores authentication credentials (BCrypt hashed) and role metadata.
-- ============================================================================
CREATE TABLE users (
    user_id       INT AUTO_INCREMENT PRIMARY KEY,
    username      VARCHAR(50)  NOT NULL,
    password_hash VARCHAR(100) NOT NULL,
    role          ENUM('ADMIN', 'FACULTY', 'STUDENT') NOT NULL,
    full_name     VARCHAR(120) NOT NULL,
    email         VARCHAR(120) NOT NULL,
    active        BOOLEAN      NOT NULL DEFAULT TRUE,
    last_login    TIMESTAMP    NULL,
    created_at    TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at    TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT uq_users_username UNIQUE (username),
    CONSTRAINT uq_users_email UNIQUE (email)
) ENGINE=InnoDB;

-- ============================================================================
-- 2. DEPARTMENTS TABLE
-- Academic departments within the institution.
-- ============================================================================
CREATE TABLE departments (
    department_id      INT AUTO_INCREMENT PRIMARY KEY,
    department_code    VARCHAR(20)  NOT NULL,
    department_name    VARCHAR(120) NOT NULL,
    head_of_department VARCHAR(120) NULL,
    description        VARCHAR(500) NULL,
    created_at         TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at         TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT uq_departments_code UNIQUE (department_code),
    CONSTRAINT uq_departments_name UNIQUE (department_name)
) ENGINE=InnoDB;

-- ============================================================================
-- 3. STUDENTS TABLE
-- Student academic and personal profiles linked to users and departments.
-- ============================================================================
CREATE TABLE students (
    student_id       INT AUTO_INCREMENT PRIMARY KEY,
    student_code     VARCHAR(30)  NOT NULL,
    user_id          INT          NOT NULL,
    department_id    INT          NOT NULL,
    full_name        VARCHAR(120) NOT NULL,
    email            VARCHAR(120) NOT NULL,
    phone            VARCHAR(20)  NOT NULL,
    date_of_birth    DATE         NOT NULL,
    gender           ENUM('MALE', 'FEMALE', 'OTHER') NOT NULL,
    address          VARCHAR(300) NULL,
    current_semester INT          NOT NULL DEFAULT 1,
    admission_year   INT          NOT NULL,
    status           ENUM('ACTIVE', 'INACTIVE', 'GRADUATED') NOT NULL DEFAULT 'ACTIVE',
    created_at       TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at       TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT uq_students_code UNIQUE (student_code),
    CONSTRAINT uq_students_user UNIQUE (user_id),
    CONSTRAINT uq_students_email UNIQUE (email),
    CONSTRAINT chk_students_semester CHECK (current_semester BETWEEN 1 AND 8),
    CONSTRAINT fk_students_user FOREIGN KEY (user_id)
        REFERENCES users (user_id) ON DELETE CASCADE ON UPDATE CASCADE,
    CONSTRAINT fk_students_department FOREIGN KEY (department_id)
        REFERENCES departments (department_id) ON DELETE RESTRICT ON UPDATE CASCADE
) ENGINE=InnoDB;

-- ============================================================================
-- 4. FACULTY TABLE
-- Faculty profiles linked to users and departments.
-- ============================================================================
CREATE TABLE faculty (
    faculty_id     INT AUTO_INCREMENT PRIMARY KEY,
    faculty_code   VARCHAR(30)  NOT NULL,
    user_id        INT          NOT NULL,
    department_id  INT          NOT NULL,
    full_name      VARCHAR(120) NOT NULL,
    email          VARCHAR(120) NOT NULL,
    phone          VARCHAR(20)  NOT NULL,
    designation    VARCHAR(80)  NOT NULL,
    qualification  VARCHAR(120) NOT NULL,
    specialization VARCHAR(150) NULL,
    joining_date   DATE         NOT NULL,
    status         ENUM('ACTIVE', 'ON_LEAVE', 'INACTIVE') NOT NULL DEFAULT 'ACTIVE',
    created_at     TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at     TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT uq_faculty_code UNIQUE (faculty_code),
    CONSTRAINT uq_faculty_user UNIQUE (user_id),
    CONSTRAINT uq_faculty_email UNIQUE (email),
    CONSTRAINT fk_faculty_user FOREIGN KEY (user_id)
        REFERENCES users (user_id) ON DELETE CASCADE ON UPDATE CASCADE,
    CONSTRAINT fk_faculty_department FOREIGN KEY (department_id)
        REFERENCES departments (department_id) ON DELETE RESTRICT ON UPDATE CASCADE
) ENGINE=InnoDB;

-- ============================================================================
-- 5. COURSES TABLE
-- Courses assigned to departments, semesters, and faculty instructors.
-- ============================================================================
CREATE TABLE courses (
    course_id     INT AUTO_INCREMENT PRIMARY KEY,
    course_code   VARCHAR(20)  NOT NULL,
    course_name   VARCHAR(150) NOT NULL,
    department_id INT          NOT NULL,
    faculty_id    INT          NULL,
    semester      INT          NOT NULL,
    credits       INT          NOT NULL DEFAULT 4,
    max_marks     INT          NOT NULL DEFAULT 100,
    pass_marks    INT          NOT NULL DEFAULT 40,
    description   VARCHAR(500) NULL,
    created_at    TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at    TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT uq_courses_code UNIQUE (course_code),
    CONSTRAINT chk_courses_semester CHECK (semester BETWEEN 1 AND 8),
    CONSTRAINT chk_courses_credits CHECK (credits BETWEEN 1 AND 10),
    CONSTRAINT fk_courses_department FOREIGN KEY (department_id)
        REFERENCES departments (department_id) ON DELETE RESTRICT ON UPDATE CASCADE,
    CONSTRAINT fk_courses_faculty FOREIGN KEY (faculty_id)
        REFERENCES faculty (faculty_id) ON DELETE SET NULL ON UPDATE CASCADE
) ENGINE=InnoDB;

-- ============================================================================
-- 6. ENROLLMENTS TABLE
-- Maps students to courses per academic year and semester.
-- ============================================================================
CREATE TABLE enrollments (
    enrollment_id   INT AUTO_INCREMENT PRIMARY KEY,
    student_id      INT         NOT NULL,
    course_id       INT         NOT NULL,
    semester        INT         NOT NULL,
    academic_year   VARCHAR(20) NOT NULL,
    enrollment_date DATE        NOT NULL,
    status          ENUM('ENROLLED', 'COMPLETED', 'DROPPED') NOT NULL DEFAULT 'ENROLLED',
    created_at      TIMESTAMP   NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at      TIMESTAMP   NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT uq_enrollment_unique UNIQUE (student_id, course_id, academic_year),
    CONSTRAINT fk_enrollments_student FOREIGN KEY (student_id)
        REFERENCES students (student_id) ON DELETE CASCADE ON UPDATE CASCADE,
    CONSTRAINT fk_enrollments_course FOREIGN KEY (course_id)
        REFERENCES courses (course_id) ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE=InnoDB;

-- ============================================================================
-- 7. ATTENDANCE TABLE
-- Daily course-wise student attendance records.
-- ============================================================================
CREATE TABLE attendance (
    attendance_id   INT AUTO_INCREMENT PRIMARY KEY,
    student_id      INT          NOT NULL,
    course_id       INT          NOT NULL,
    attendance_date DATE         NOT NULL,
    status          ENUM('PRESENT', 'ABSENT', 'LEAVE') NOT NULL,
    marked_by       INT          NULL,
    remarks         VARCHAR(255) NULL,
    created_at      TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at      TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT uq_attendance_daily UNIQUE (student_id, course_id, attendance_date),
    CONSTRAINT fk_attendance_student FOREIGN KEY (student_id)
        REFERENCES students (student_id) ON DELETE CASCADE ON UPDATE CASCADE,
    CONSTRAINT fk_attendance_course FOREIGN KEY (course_id)
        REFERENCES courses (course_id) ON DELETE CASCADE ON UPDATE CASCADE,
    CONSTRAINT fk_attendance_faculty FOREIGN KEY (marked_by)
        REFERENCES faculty (faculty_id) ON DELETE SET NULL ON UPDATE CASCADE
) ENGINE=InnoDB;

-- ============================================================================
-- 8. FEE STRUCTURES TABLE
-- Defines department and semester-wise academic fee components.
-- ============================================================================
CREATE TABLE fee_structures (
    fee_structure_id INT AUTO_INCREMENT PRIMARY KEY,
    department_id    INT            NOT NULL,
    semester         INT            NOT NULL,
    academic_year    VARCHAR(20)    NOT NULL,
    tuition_fee      DECIMAL(10, 2) NOT NULL DEFAULT 0.00,
    lab_fee          DECIMAL(10, 2) NOT NULL DEFAULT 0.00,
    library_fee      DECIMAL(10, 2) NOT NULL DEFAULT 0.00,
    exam_fee         DECIMAL(10, 2) NOT NULL DEFAULT 0.00,
    other_fee        DECIMAL(10, 2) NOT NULL DEFAULT 0.00,
    total_amount     DECIMAL(10, 2) NOT NULL,
    due_date         DATE           NOT NULL,
    created_at       TIMESTAMP      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at       TIMESTAMP      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT uq_fee_structure UNIQUE (department_id, semester, academic_year),
    CONSTRAINT fk_fee_structures_department FOREIGN KEY (department_id)
        REFERENCES departments (department_id) ON DELETE RESTRICT ON UPDATE CASCADE
) ENGINE=InnoDB;

-- ============================================================================
-- 9. FEE PAYMENTS TABLE
-- Tracks student fee payment transactions, references, and receipts.
-- ============================================================================
CREATE TABLE fee_payments (
    payment_id       INT AUTO_INCREMENT PRIMARY KEY,
    student_id       INT            NOT NULL,
    fee_structure_id INT            NOT NULL,
    amount_paid      DECIMAL(10, 2) NOT NULL,
    payment_date     DATE           NOT NULL,
    payment_mode     ENUM('CASH', 'BANK_TRANSFER', 'CHEQUE', 'DEMAND_DRAFT', 'CARD_COUNTER') NOT NULL,
    transaction_ref  VARCHAR(60)    NOT NULL,
    receipt_number   VARCHAR(60)    NOT NULL,
    status           ENUM('PAID', 'PARTIAL', 'PENDING', 'OVERDUE') NOT NULL DEFAULT 'PAID',
    remarks          VARCHAR(255)   NULL,
    recorded_by      INT            NULL,
    created_at       TIMESTAMP      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at       TIMESTAMP      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT uq_fee_payment_txn UNIQUE (transaction_ref),
    CONSTRAINT uq_fee_payment_receipt UNIQUE (receipt_number),
    CONSTRAINT fk_fee_payments_student FOREIGN KEY (student_id)
        REFERENCES students (student_id) ON DELETE CASCADE ON UPDATE CASCADE,
    CONSTRAINT fk_fee_payments_structure FOREIGN KEY (fee_structure_id)
        REFERENCES fee_structures (fee_structure_id) ON DELETE RESTRICT ON UPDATE CASCADE,
    CONSTRAINT fk_fee_payments_recorder FOREIGN KEY (recorded_by)
        REFERENCES users (user_id) ON DELETE SET NULL ON UPDATE CASCADE
) ENGINE=InnoDB;

-- ============================================================================
-- 10. EXAMINATIONS TABLE
-- Examination schedules and grading thresholds per course.
-- ============================================================================
CREATE TABLE examinations (
    exam_id       INT AUTO_INCREMENT PRIMARY KEY,
    exam_name     VARCHAR(120) NOT NULL,
    exam_type     ENUM('MID_TERM', 'FINAL', 'INTERNAL', 'SUPPLEMENTARY') NOT NULL,
    course_id     INT          NOT NULL,
    semester      INT          NOT NULL,
    academic_year VARCHAR(20)  NOT NULL,
    exam_date     DATE         NOT NULL,
    max_marks     DECIMAL(6,2) NOT NULL DEFAULT 100.00,
    pass_marks    DECIMAL(6,2) NOT NULL DEFAULT 40.00,
    created_at    TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at    TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT uq_exam_course_year UNIQUE (exam_name, course_id, academic_year),
    CONSTRAINT fk_examinations_course FOREIGN KEY (course_id)
        REFERENCES courses (course_id) ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE=InnoDB;

-- ============================================================================
-- 11. RESULTS TABLE
-- Student marks, calculated percentage, grade, and pass/fail status.
-- ============================================================================
CREATE TABLE results (
    result_id      INT AUTO_INCREMENT PRIMARY KEY,
    exam_id        INT          NOT NULL,
    student_id     INT          NOT NULL,
    marks_obtained DECIMAL(6,2) NOT NULL,
    percentage     DECIMAL(5,2) NOT NULL,
    grade          VARCHAR(5)   NOT NULL,
    grade_points   DECIMAL(4,2) NOT NULL,
    result_status  ENUM('PASS', 'FAIL') NOT NULL,
    remarks        VARCHAR(255) NULL,
    entered_by     INT          NULL,
    created_at     TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at     TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT uq_result_exam_student UNIQUE (exam_id, student_id),
    CONSTRAINT fk_results_exam FOREIGN KEY (exam_id)
        REFERENCES examinations (exam_id) ON DELETE CASCADE ON UPDATE CASCADE,
    CONSTRAINT fk_results_student FOREIGN KEY (student_id)
        REFERENCES students (student_id) ON DELETE CASCADE ON UPDATE CASCADE,
    CONSTRAINT fk_results_faculty FOREIGN KEY (entered_by)
        REFERENCES faculty (faculty_id) ON DELETE SET NULL ON UPDATE CASCADE
) ENGINE=InnoDB;

-- ============================================================================
-- 12. NOTICES TABLE
-- Campus announcements with publication/expiry windows and categories.
-- ============================================================================
CREATE TABLE notices (
    notice_id    INT AUTO_INCREMENT PRIMARY KEY,
    title        VARCHAR(180) NOT NULL,
    content      TEXT         NOT NULL,
    category     ENUM('GENERAL', 'ACADEMIC', 'EXAMINATION', 'FEES', 'EVENT', 'URGENT') NOT NULL DEFAULT 'GENERAL',
    target_role  ENUM('ALL', 'ADMIN', 'FACULTY', 'STUDENT') NOT NULL DEFAULT 'ALL',
    publish_date DATE         NOT NULL,
    expiry_date  DATE         NOT NULL,
    is_important BOOLEAN      NOT NULL DEFAULT FALSE,
    published_by INT          NULL,
    created_at   TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at   TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_notices_publisher FOREIGN KEY (published_by)
        REFERENCES users (user_id) ON DELETE SET NULL ON UPDATE CASCADE
) ENGINE=InnoDB;

-- ============================================================================
-- HELPFUL INDEXES FOR SEARCH AND REPORTING PERFORMANCE
-- ============================================================================
CREATE INDEX idx_students_name ON students (full_name);
CREATE INDEX idx_students_dept_sem ON students (department_id, current_semester);
CREATE INDEX idx_faculty_name ON faculty (full_name);
CREATE INDEX idx_attendance_date ON attendance (attendance_date);
CREATE INDEX idx_fee_payments_student ON fee_payments (student_id);
CREATE INDEX idx_notices_dates ON notices (publish_date, expiry_date);

-- ============================================================================
-- INITIAL REFERENCE DATA (DEPARTMENTS & FEE STRUCTURES)
-- Note: Sample user accounts (with BCrypt-hashed passwords), students, faculty,
-- courses, enrollments, attendance, payments, exams, results, and notices are
-- automatically seeded by com.campusflow.config.SampleDataSeeder on first run
-- when the users table is empty.
-- ============================================================================
INSERT INTO departments (department_code, department_name, head_of_department, description) VALUES
('CSE', 'Computer Science and Engineering', 'Dr. Ananya Sharma', 'Algorithms, Software Engineering, AI, and Distributed Systems'),
('ECE', 'Electronics and Communication Engineering', 'Dr. Rajesh Iyer', 'Embedded Systems, VLSI, Signal Processing, and IoT'),
('ME',  'Mechanical Engineering', 'Dr. Vikram Patel', 'Thermodynamics, Robotics, CAD/CAM, and Manufacturing'),
('BBA', 'Business Administration', 'Prof. Meera Nair', 'Management, Finance, Operations, and Marketing');
