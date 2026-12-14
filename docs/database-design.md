# CampusFlow – Database Design

## 1. Overview

The MySQL database **`campusflow_db`** is designed in Third Normal Form (3NF) using InnoDB for foreign key enforcement and ACID transactions. Every table uses surrogate integer primary keys (`AUTO_INCREMENT`), appropriate unique constraints, and `created_at` / `updated_at` audit timestamps.

## 2. Entity-Relationship Diagram

```mermaid
erDiagram
    USERS ||--o| STUDENTS : "authenticates"
    USERS ||--o| FACULTY : "authenticates"
    USERS ||--o{ NOTICES : "publishes"
    USERS ||--o{ FEE_PAYMENTS : "records"

    DEPARTMENTS ||--o{ STUDENTS : "contains"
    DEPARTMENTS ||--o{ FACULTY : "employs"
    DEPARTMENTS ||--o{ COURSES : "offers"
    DEPARTMENTS ||--o{ FEE_STRUCTURES : "defines"

    FACULTY ||--o{ COURSES : "teaches"
    FACULTY ||--o{ ATTENDANCE : "marks"
    FACULTY ||--o{ RESULTS : "enters"

    STUDENTS ||--o{ ENROLLMENTS : "registers"
    COURSES ||--o{ ENROLLMENTS : "has"

    STUDENTS ||--o{ ATTENDANCE : "attends"
    COURSES ||--o{ ATTENDANCE : "tracks"

    FEE_STRUCTURES ||--o{ FEE_PAYMENTS : "billed_under"
    STUDENTS ||--o{ FEE_PAYMENTS : "pays"

    COURSES ||--o{ EXAMINATIONS : "schedules"
    EXAMINATIONS ||--o{ RESULTS : "evaluates"
    STUDENTS ||--o{ RESULTS : "earns"
```

## 3. Table Summary

| # | Table | Purpose | Key Constraints |
| :--- | :--- | :--- | :--- |
| 1 | `users` | Login credentials and role assignment | `UNIQUE(username)`, `UNIQUE(email)` |
| 2 | `departments` | Academic departments | `UNIQUE(department_code)`, `UNIQUE(department_name)` |
| 3 | `students` | Student profiles linked to `users` and `departments` | `UNIQUE(student_code)`, `UNIQUE(user_id)`, `UNIQUE(email)` |
| 4 | `faculty` | Faculty profiles linked to `users` and `departments` | `UNIQUE(faculty_code)`, `UNIQUE(user_id)`, `UNIQUE(email)` |
| 5 | `courses` | Semester-wise subjects & assigned instructor | `UNIQUE(course_code)`, `FK(department_id)`, `FK(faculty_id)` |
| 6 | `enrollments` | Student-to-course mapping per academic year | `UNIQUE(student_id, course_id, academic_year)` |
| 7 | `attendance` | Daily course-wise attendance (`PRESENT`/`ABSENT`/`LEAVE`) | `UNIQUE(student_id, course_id, attendance_date)` |
| 8 | `fee_structures` | Department & semester fee breakdown and due date | `UNIQUE(department_id, semester, academic_year)` |
| 9 | `fee_payments` | Recorded transactions, references, and receipts | `UNIQUE(transaction_ref)`, `UNIQUE(receipt_number)` |
| 10 | `examinations` | Course examination definitions and pass thresholds | `UNIQUE(exam_name, course_id, academic_year)` |
| 11 | `results` | Student marks, percentage, grade, grade points, status | `UNIQUE(exam_id, student_id)` |
| 12 | `notices` | Campus announcements with publish/expiry windows | `FK(published_by -> users.user_id)` |

## 4. Transactional Integrity

Multi-record operations run inside `DatabaseConfig.executeInTransaction(...)` (`conn.setAutoCommit(false)`):
- **Student Registration & Update:** Atomically creates/updates both `users` and `students`.
- **Faculty Registration & Update:** Atomically creates/updates both `users` and `faculty`.
- **Batch Attendance Marking:** Upserts all student attendance rows for a course and date in one batch transaction.
- **Batch Marks Entry:** Evaluates and upserts all student exam results for an examination atomically.
- **Fee Payment Recording:** Validates remaining balance and inserts the payment transaction atomically.
