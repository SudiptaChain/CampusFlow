# CampusFlow – Smart Campus Management System

**CampusFlow** is a Java Swing and MySQL desktop application built to digitize and streamline college administration. It centralizes student records, faculty management, course enrollments, daily attendance, semester fee tracking, examination grading, campus notices, and analytics inside a role-based desktop portal.

---

## 1. Problem Statement

Many academic institutions still rely on disconnected spreadsheets, paper registers, and manual fee ledgers across departments. This leads to duplicate student records, delayed attendance shortage alerts, manual grade calculation errors, and inconsistent fee tracking. **CampusFlow** solves this by unifying all core academic and administrative workflows in a single, database-backed Java desktop application.

## 2. Objectives

- Provide a centralized, normalized MySQL repository (`campusflow_db`) with strict referential integrity.
- Enforce secure role-based access control (**Administrator**, **Faculty**, **Student**) with BCrypt password hashing.
- Automate routine academic calculations: attendance percentages, threshold alerts, fee balances, receipt generation, exam grades, and SGPA.
- Deliver a clean, commercial-grade Java Swing desktop UI with searchable tables, validation, confirmation dialogs, and JFreeChart analytics.

## 3. Technology Stack

| Component | Technology |
| :--- | :--- |
| Language | Java 17 |
| Desktop GUI | Java Swing + FlatLaf 3.5.4 |
| Charts & Analytics | JFreeChart 1.5.5 |
| Database | MySQL 8.x (`campusflow_db`) |
| Connectivity | JDBC (`mysql-connector-j` 8.4.0) with `PreparedStatement` |
| Security | BCrypt (`jbcrypt` 0.4) |
| Build & Dependency Tool | Apache Maven |
| Unit Testing | JUnit 5 (`junit-jupiter` 5.11.3) |

## 4. Core Features

- **Role-Based Dashboards:** Dedicated navigation and permissions for Administrator, Faculty, and Student portals.
- **Student Management:** Auto-generated unique IDs (`CF-YYYY-DEPT-NNN`), duplicate prevention, search by ID/name, department/semester filtering, profile viewer, and delete confirmation.
- **Faculty Management:** Register faculty with linked login credentials, search/filter, view profiles, and assign courses.
- **Department & Course Management:** Manage departments, semester-wise courses, credit rules, faculty assignment, and student enrollments.
- **Attendance Management:** Daily batch attendance (`PRESENT`, `ABSENT`, `LEAVE`), percentage calculation, course-wise reports, and configurable low-attendance threshold alerts.
- **Fee Management:** Department/semester fee structures, partial or full fee recording, transaction reference tracking, overdue detection, and formatted text receipts.
- **Examinations & Results:** Schedule exams, batch marks entry, configurable grading scale rules, pass/fail evaluation, and semester SGPA reports.
- **Notice Board:** Categorized announcements with publish/expiry date windows and important notice highlights.
- **Reports & Analytics:** KPI cards, JFreeChart bar/pie charts, department distribution, attendance statistics, fee summaries, and pass/fail analytics.

## 5. Application Architecture

CampusFlow follows a strict 6-layer architecture:

1. **Presentation Layer (`com.campusflow.view`)** – Java Swing frames, dialogs, and role-specific panels.
2. **Controller Layer (`com.campusflow.controller`)** – Mediates UI events and enforces `SessionManager` role authorization.
3. **Service Layer (`com.campusflow.service`)** – Implements business rules, calculations, duplicate checks, and transactions.
4. **DAO Layer (`com.campusflow.dao`)** – JDBC repositories using parameterized `PreparedStatement` queries.
5. **Model Layer (`com.campusflow.model`)** – OOP domain entities (`BaseEntity`, `Person`, `Student`, `Faculty`, etc.) and DTOs.
6. **Utility & Config Layer (`com.campusflow.config`, `com.campusflow.util`)** – JDBC connection/transaction management, BCrypt hashing, input validation, and UI styling.

See [docs/architecture.md](docs/architecture.md) for detailed architecture and data-flow diagrams.

## 6. Database Schema Overview

The MySQL database `campusflow_db` contains 12 normalized tables:
`users`, `departments`, `students`, `faculty`, `courses`, `enrollments`, `attendance`, `fee_structures`, `fee_payments`, `examinations`, `results`, and `notices`.

See [database/database.sql](database/database.sql) and [docs/database-design.md](docs/database-design.md) for the complete schema and ER diagram.

## 7. Installation Instructions

### Prerequisites
- **Java Development Kit (JDK) 17** or **21**
- **Apache Maven 3.8+**
- **MySQL Server 8.0+**

### Step 1: Initialize the MySQL Database
Run the schema script in MySQL:
```sql
SOURCE database/database.sql;
```
Or from the terminal:
```bash
mysql -u root -p < database/database.sql
```

### Step 2: Configure Database Credentials
Update `src/main/resources/db.properties` (or set environment variables `CAMPUSFLOW_DB_URL`, `CAMPUSFLOW_DB_USER`, `CAMPUSFLOW_DB_PASS`):
```properties
db.url=jdbc:mysql://localhost:3306/campusflow_db?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC
db.username=root
db.password=your_mysql_password
```
You can also configure and test the MySQL connection directly inside the application using the **DB Settings** button on the Login screen.

### Step 3: Build, Test, and Run
```bash
# Run unit tests
mvn test

# Package executable JAR
mvn package

# Run the application
mvn exec:java
```
Or launch the shaded JAR after `mvn package`:
```bash
java -jar target/CampusFlow-1.0.0.jar
```

## 8. Sample Login Instructions

On first startup against an initialized `campusflow_db`, `SampleDataSeeder` automatically creates BCrypt-hashed sample accounts and realistic demo data (departments, courses, enrollments, attendance, fees, results, and notices) if the `users` table is empty:

| Role | Username | Password |
| :--- | :--- | :--- |
| Administrator | `admin` | `Admin@123` |
| Faculty (CSE) | `faculty1` | `Faculty@123` |
| Faculty (ECE) | `faculty2` | `Faculty@123` |
| Student (CSE) | `student1` | `Student@123` |
| Student (CSE - Low Attendance Demo) | `student2` | `Student@123` |
| Student (ECE - Overdue Fee Demo) | `student3` | `Student@123` |

The login screen also includes **Demo** quick-fill buttons for **Admin**, **Faculty**, and **Student**.

## 9. Screenshots Section

After launching the application locally (`mvn exec:java`), capture and place screenshots in `docs/screenshots/`:
- `login-screen.png` – Split-pane login portal with MySQL connection indicator
- `admin-dashboard.png` – Administrator KPI cards, JFreeChart analytics, and notice board
- `attendance-marking.png` – Faculty/Admin daily batch attendance and threshold alerts
- `fee-receipt.png` – Fee payment tracking and generated official receipt
- `student-results.png` – Student semester grade report and SGPA summary

## 10. Future Enhancements

- Export attendance reports, semester mark sheets, and fee receipts directly to PDF.
- Automated email notifications for low attendance and overdue fee reminders.
- Timetable and classroom scheduling module.
- Backup and restore utility for `campusflow_db` from the Admin settings panel.
