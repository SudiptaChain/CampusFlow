# CampusFlow – System Architecture

## 1. Layered Architecture Overview

CampusFlow strictly separates UI rendering, access control, business logic, and SQL persistence across six layers:

```text
+-------------------------------------------------------------------+
|  Presentation Layer (com.campusflow.view)                         |
|  LoginFrame, MainDashboardFrame, Role Panels, Dialogs, Components |
+-------------------------------------------------------------------+
                                  |
                                  v
+-------------------------------------------------------------------+
|  Controller Layer (com.campusflow.controller)                     |
|  AuthController, StudentController, FeeController, ExamController |
|  (Enforces SessionManager.requireRole(...) authorization checks)  |
+-------------------------------------------------------------------+
                                  |
                                  v
+-------------------------------------------------------------------+
|  Service Layer (com.campusflow.service & service.impl)            |
|  Validation, Business Rules, Calculations, Transaction Boundaries |
+-------------------------------------------------------------------+
                                  |
                                  v
+-------------------------------------------------------------------+
|  DAO Layer (com.campusflow.dao & dao.impl)                        |
|  CrudDao<T, ID>, Jdbc*Dao using PreparedStatements                |
+-------------------------------------------------------------------+
                                  |
                                  v
+-------------------------------------------------------------------+
|  Model & Utility Layers (model, exception, config, util)          |
|  BaseEntity, Person, Student, Faculty, BCrypt, ValidationUtil     |
+-------------------------------------------------------------------+
```

## 2. Object-Oriented Design Principles

- **Abstraction:** `CrudDao<T, ID>`, `TransactionRunner`, and service interfaces (`StudentService`, `FeeService`, `AttendanceService`, etc.) decouple behavior from JDBC implementation details.
- **Inheritance:** `BaseEntity` provides shared audit timestamps (`createdAt`, `updatedAt`) and abstract `getDisplayTitle()`. `Person` extends `BaseEntity` with common identity fields shared by `Student` and `Faculty`.
- **Polymorphism:** `Person#getIdentifierCode()` and `Person#getRoleLabel()` behave polymorphically across `Student` and `Faculty`; all UI panels implement `RefreshablePanel#refreshData()` so `MainDashboardFrame` refreshes any active screen uniformly.
- **Encapsulation:** Entity fields are private with controlled getters/setters; sensitive credentials (`passwordHash`) are never exposed in UI tables and are verified exclusively via `PasswordUtil.verifyPassword(...)`.
- **Exception Handling:** Domain-specific checked exceptions (`ValidationException`, `AuthenticationException`, `AuthorizationException`, `DuplicateRecordException`, `ResourceNotFoundException`, `DatabaseException`) extend `CampusFlowException`.

## 3. Data Flow Explanation

1. **User Action:** A user interacts with a Swing view (e.g., submitting the Student Registration dialog in `StudentManagementPanel`).
2. **Controller Mediation:** The view invokes `StudentController.registerStudent(...)`, which verifies that the active `SessionManager` holds `UserRole.ADMIN`.
3. **Service Validation & Transaction:** `StudentServiceImpl` validates inputs via `ValidationUtil`, checks email/username/student-code uniqueness, generates a unique `CF-YYYY-DEPT-NNN` code if omitted, hashes the password via `PasswordUtil.hashPassword(...)` (BCrypt), and opens an atomic transaction via `TransactionRunner`.
4. **Atomic Persistence:** `JdbcUserDao.save(conn, user)` inserts the `users` row and obtains the generated `user_id`, then `JdbcStudentDao.save(conn, student)` inserts the `students` row before committing.
5. **UI Feedback:** On success, the view displays a confirmation dialog with the assigned student ID and calls `refreshData()`. On failure, the transaction rolls back and `MessageDialog.showError(...)` displays the exact cause.

## 4. Security Architecture

- **Password Storage:** BCrypt (`org.mindrot.jbcrypt.BCrypt`, work factor 10) with per-password random salts.
- **SQL Injection Prevention:** 100% of queries use JDBC `PreparedStatement` with bound parameters (`?`).
- **Role-Based Access Control:** Both the UI navigation (`MainDashboardFrame`) and the Controller layer (`SessionManager.requireRole(...)`) enforce role boundaries. Students are additionally restricted to viewing only their own profile, attendance, results, and fee records.
