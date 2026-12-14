package com.campusflow;

import com.campusflow.config.TransactionRunner;
import com.campusflow.dao.*;
import com.campusflow.model.*;
import com.campusflow.model.enums.NoticeTargetRole;

import java.sql.Connection;
import java.time.LocalDate;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Lightweight in-memory DAO implementations for deterministic JUnit 5 service tests.
 */
public final class InMemoryTestSupport {
    private InMemoryTestSupport() {
    }

    public static final TransactionRunner NO_OP_TX = callback -> {
        try {
            return callback.execute(null);
        } catch (com.campusflow.exception.CampusFlowException e) {
            throw e;
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    };

    public static class InMemoryUserDao implements UserDao {
        private final Map<Integer, User> store = new LinkedHashMap<>();
        private final AtomicInteger seq = new AtomicInteger(1);

        @Override
        public User save(User entity) {
            return save(null, entity);
        }

        @Override
        public User save(Connection conn, User user) {
            int id = seq.getAndIncrement();
            user.setUserId(id);
            store.put(id, user);
            return user;
        }

        @Override
        public void update(User entity) {
            update(null, entity);
        }

        @Override
        public void update(Connection conn, User user) {
            store.put(user.getUserId(), user);
        }

        @Override
        public void deleteById(Integer id) {
            store.remove(id);
        }

        @Override
        public void deleteById(Connection conn, int userId) {
            store.remove(userId);
        }

        @Override
        public Optional<User> findById(Integer id) {
            return Optional.ofNullable(store.get(id));
        }

        @Override
        public Optional<User> findByUsername(String username) {
            return store.values().stream().filter(u -> u.getUsername().equalsIgnoreCase(username)).findFirst();
        }

        @Override
        public Optional<User> findByEmail(String email) {
            return store.values().stream().filter(u -> u.getEmail().equalsIgnoreCase(email)).findFirst();
        }

        @Override
        public List<User> findAll() {
            return new ArrayList<>(store.values());
        }

        @Override
        public void updateLastLogin(int userId) {
            Optional.ofNullable(store.get(userId)).ifPresent(u -> u.setLastLogin(java.time.LocalDateTime.now()));
        }

        @Override
        public void updatePasswordHash(int userId, String newHash) {
            Optional.ofNullable(store.get(userId)).ifPresent(u -> u.setPasswordHash(newHash));
        }

        @Override
        public void updateActiveStatus(int userId, boolean active) {
            Optional.ofNullable(store.get(userId)).ifPresent(u -> u.setActive(active));
        }

        @Override
        public long countAll() {
            return store.size();
        }
    }

    public static class InMemoryDepartmentDao implements DepartmentDao {
        private final Map<Integer, Department> store = new LinkedHashMap<>();
        private final AtomicInteger seq = new AtomicInteger(1);

        @Override
        public Department save(Department d) {
            d.setDepartmentId(seq.getAndIncrement());
            store.put(d.getDepartmentId(), d);
            return d;
        }

        @Override
        public void update(Department d) {
            store.put(d.getDepartmentId(), d);
        }

        @Override
        public void deleteById(Integer id) {
            store.remove(id);
        }

        @Override
        public Optional<Department> findById(Integer id) {
            return Optional.ofNullable(store.get(id));
        }

        @Override
        public Optional<Department> findByCode(String code) {
            return store.values().stream().filter(d -> d.getDepartmentCode().equalsIgnoreCase(code)).findFirst();
        }

        @Override
        public Optional<Department> findByName(String name) {
            return store.values().stream().filter(d -> d.getDepartmentName().equalsIgnoreCase(name)).findFirst();
        }

        @Override
        public List<Department> findAll() {
            return new ArrayList<>(store.values());
        }
    }

    public static class InMemoryStudentDao implements StudentDao {
        private final Map<Integer, Student> store = new LinkedHashMap<>();
        private final AtomicInteger seq = new AtomicInteger(1);

        @Override
        public Student save(Student s) {
            return save(null, s);
        }

        @Override
        public Student save(Connection conn, Student s) {
            s.setStudentId(seq.getAndIncrement());
            store.put(s.getStudentId(), s);
            return s;
        }

        @Override
        public void update(Student s) {
            update(null, s);
        }

        @Override
        public void update(Connection conn, Student s) {
            store.put(s.getStudentId(), s);
        }

        @Override
        public void deleteById(Integer id) {
            store.remove(id);
        }

        @Override
        public Optional<Student> findById(Integer id) {
            return Optional.ofNullable(store.get(id));
        }

        @Override
        public Optional<Student> findByStudentCode(String code) {
            return store.values().stream().filter(s -> s.getStudentCode().equalsIgnoreCase(code)).findFirst();
        }

        @Override
        public Optional<Student> findByUserId(int userId) {
            return store.values().stream().filter(s -> s.getUserId() == userId).findFirst();
        }

        @Override
        public Optional<Student> findByEmail(String email) {
            return store.values().stream().filter(s -> s.getEmail().equalsIgnoreCase(email)).findFirst();
        }

        @Override
        public List<Student> findAll() {
            return new ArrayList<>(store.values());
        }

        @Override
        public List<Student> search(String keyword) {
            String kw = keyword.toLowerCase();
            return store.values().stream()
                    .filter(s -> s.getFullName().toLowerCase().contains(kw) || s.getStudentCode().toLowerCase().contains(kw))
                    .toList();
        }

        @Override
        public List<Student> findByDepartmentAndSemester(Integer deptId, Integer sem) {
            return store.values().stream()
                    .filter(s -> (deptId == null || s.getDepartmentId() == deptId)
                            && (sem == null || s.getCurrentSemester() == sem))
                    .toList();
        }

        @Override
        public int getNextSequenceForDepartmentYear(int departmentId, int admissionYear) {
            return (int) store.values().stream()
                    .filter(s -> s.getDepartmentId() == departmentId && s.getAdmissionYear() == admissionYear)
                    .count() + 1;
        }

        @Override
        public long countAll() {
            return store.size();
        }
    }

    public static class InMemoryFacultyDao implements FacultyDao {
        private final Map<Integer, Faculty> store = new LinkedHashMap<>();
        private final AtomicInteger seq = new AtomicInteger(1);

        @Override
        public Faculty save(Faculty f) { return save(null, f); }

        @Override
        public Faculty save(Connection conn, Faculty f) {
            f.setFacultyId(seq.getAndIncrement());
            store.put(f.getFacultyId(), f);
            return f;
        }

        @Override
        public void update(Faculty f) { update(null, f); }

        @Override
        public void update(Connection conn, Faculty f) { store.put(f.getFacultyId(), f); }

        @Override
        public void deleteById(Integer id) { store.remove(id); }

        @Override
        public Optional<Faculty> findById(Integer id) { return Optional.ofNullable(store.get(id)); }

        @Override
        public Optional<Faculty> findByFacultyCode(String code) {
            return store.values().stream().filter(f -> f.getFacultyCode().equalsIgnoreCase(code)).findFirst();
        }

        @Override
        public Optional<Faculty> findByUserId(int userId) {
            return store.values().stream().filter(f -> f.getUserId() == userId).findFirst();
        }

        @Override
        public Optional<Faculty> findByEmail(String email) {
            return store.values().stream().filter(f -> f.getEmail().equalsIgnoreCase(email)).findFirst();
        }

        @Override
        public List<Faculty> search(String keyword) { return findAll(); }

        @Override
        public int getNextSequenceForDepartmentYear(int deptId, int year) { return store.size() + 1; }

        @Override
        public long countAll() { return store.size(); }

        @Override
        public List<Faculty> findAll() { return new ArrayList<>(store.values()); }
    }

    public static class InMemoryCourseDao implements CourseDao {
        private final Map<Integer, Course> store = new LinkedHashMap<>();
        private final AtomicInteger seq = new AtomicInteger(1);

        @Override
        public Course save(Course c) {
            c.setCourseId(seq.getAndIncrement());
            store.put(c.getCourseId(), c);
            return c;
        }

        @Override
        public void update(Course c) { store.put(c.getCourseId(), c); }

        @Override
        public void deleteById(Integer id) { store.remove(id); }

        @Override
        public Optional<Course> findById(Integer id) { return Optional.ofNullable(store.get(id)); }

        @Override
        public Optional<Course> findByCourseCode(String code) {
            return store.values().stream().filter(c -> c.getCourseCode().equalsIgnoreCase(code)).findFirst();
        }

        @Override
        public List<Course> findByDepartment(int deptId) {
            return store.values().stream().filter(c -> c.getDepartmentId() == deptId).toList();
        }

        @Override
        public List<Course> findByFaculty(int facultyId) {
            return store.values().stream().filter(c -> Objects.equals(c.getFacultyId(), facultyId)).toList();
        }

        @Override
        public List<Course> search(String keyword) { return findAll(); }

        @Override
        public void assignFaculty(int courseId, Integer facultyId) {
            Optional.ofNullable(store.get(courseId)).ifPresent(c -> c.setFacultyId(facultyId));
        }

        @Override
        public List<Course> findAll() { return new ArrayList<>(store.values()); }
    }

    public static class InMemoryEnrollmentDao implements EnrollmentDao {
        private final Map<Integer, Enrollment> store = new LinkedHashMap<>();
        private final AtomicInteger seq = new AtomicInteger(1);

        @Override
        public Enrollment save(Enrollment e) {
            e.setEnrollmentId(seq.getAndIncrement());
            store.put(e.getEnrollmentId(), e);
            return e;
        }

        @Override
        public void update(Enrollment e) { store.put(e.getEnrollmentId(), e); }

        @Override
        public void deleteById(Integer id) { store.remove(id); }

        @Override
        public Optional<Enrollment> findById(Integer id) { return Optional.ofNullable(store.get(id)); }

        @Override
        public Optional<Enrollment> findByStudentCourseYear(int studentId, int courseId, String year) {
            return store.values().stream()
                    .filter(e -> e.getStudentId() == studentId && e.getCourseId() == courseId
                            && e.getAcademicYear().equalsIgnoreCase(year))
                    .findFirst();
        }

        @Override
        public List<Enrollment> findByCourse(int courseId) {
            return store.values().stream().filter(e -> e.getCourseId() == courseId).toList();
        }

        @Override
        public List<Enrollment> findByStudent(int studentId) {
            return store.values().stream().filter(e -> e.getStudentId() == studentId).toList();
        }

        @Override
        public List<Enrollment> findAll() { return new ArrayList<>(store.values()); }
    }

    public static class InMemoryAttendanceDao implements AttendanceDao {
        private final Map<Integer, Attendance> store = new LinkedHashMap<>();
        private final AtomicInteger seq = new AtomicInteger(1);

        @Override
        public Attendance save(Attendance a) {
            a.setAttendanceId(seq.getAndIncrement());
            store.put(a.getAttendanceId(), a);
            return a;
        }

        @Override
        public void update(Attendance a) { store.put(a.getAttendanceId(), a); }

        @Override
        public void upsertBatch(Connection conn, List<Attendance> records) {
            for (Attendance a : records) {
                Optional<Attendance> existing = findByStudentCourseDate(a.getStudentId(), a.getCourseId(), a.getAttendanceDate());
                if (existing.isPresent()) {
                    a.setAttendanceId(existing.get().getAttendanceId());
                    store.put(a.getAttendanceId(), a);
                } else {
                    save(a);
                }
            }
        }

        @Override
        public void deleteById(Integer id) { store.remove(id); }

        @Override
        public Optional<Attendance> findById(Integer id) { return Optional.ofNullable(store.get(id)); }

        @Override
        public Optional<Attendance> findByStudentCourseDate(int studentId, int courseId, LocalDate date) {
            return store.values().stream()
                    .filter(a -> a.getStudentId() == studentId && a.getCourseId() == courseId
                            && a.getAttendanceDate().equals(date))
                    .findFirst();
        }

        @Override
        public List<Attendance> findByStudent(int studentId) {
            return store.values().stream().filter(a -> a.getStudentId() == studentId).toList();
        }

        @Override
        public List<Attendance> findByCourseAndDate(int courseId, LocalDate date) {
            return store.values().stream()
                    .filter(a -> a.getCourseId() == courseId && a.getAttendanceDate().equals(date))
                    .toList();
        }

        @Override
        public List<Attendance> findByCourse(int courseId) {
            return store.values().stream().filter(a -> a.getCourseId() == courseId).toList();
        }

        @Override
        public List<Attendance> findAll() { return new ArrayList<>(store.values()); }
    }

    public static class InMemoryFeeStructureDao implements FeeStructureDao {
        private final Map<Integer, FeeStructure> store = new LinkedHashMap<>();
        private final AtomicInteger seq = new AtomicInteger(1);

        @Override
        public FeeStructure save(FeeStructure fs) {
            fs.setFeeStructureId(seq.getAndIncrement());
            store.put(fs.getFeeStructureId(), fs);
            return fs;
        }

        @Override
        public void update(FeeStructure fs) { store.put(fs.getFeeStructureId(), fs); }

        @Override
        public void deleteById(Integer id) { store.remove(id); }

        @Override
        public Optional<FeeStructure> findById(Integer id) { return Optional.ofNullable(store.get(id)); }

        @Override
        public Optional<FeeStructure> findByDeptSemesterYear(int deptId, int sem, String year) {
            return store.values().stream()
                    .filter(fs -> fs.getDepartmentId() == deptId && fs.getSemester() == sem
                            && fs.getAcademicYear().equalsIgnoreCase(year))
                    .findFirst();
        }

        @Override
        public List<FeeStructure> findAll() { return new ArrayList<>(store.values()); }
    }

    public static class InMemoryFeePaymentDao implements FeePaymentDao {
        private final Map<Integer, FeePayment> store = new LinkedHashMap<>();
        private final AtomicInteger seq = new AtomicInteger(1);

        @Override
        public FeePayment save(FeePayment p) { return save(null, p); }

        @Override
        public FeePayment save(Connection conn, FeePayment p) {
            p.setPaymentId(seq.getAndIncrement());
            store.put(p.getPaymentId(), p);
            return p;
        }

        @Override
        public void update(FeePayment p) { store.put(p.getPaymentId(), p); }

        @Override
        public void deleteById(Integer id) { store.remove(id); }

        @Override
        public Optional<FeePayment> findById(Integer id) { return Optional.ofNullable(store.get(id)); }

        @Override
        public Optional<FeePayment> findByTransactionRef(String ref) {
            return store.values().stream().filter(p -> p.getTransactionRef().equalsIgnoreCase(ref)).findFirst();
        }

        @Override
        public Optional<FeePayment> findByReceiptNumber(String rcp) {
            return store.values().stream().filter(p -> p.getReceiptNumber().equalsIgnoreCase(rcp)).findFirst();
        }

        @Override
        public List<FeePayment> findByStudent(int studentId) {
            return store.values().stream().filter(p -> p.getStudentId() == studentId).toList();
        }

        @Override
        public List<FeePayment> findByStudentAndStructure(int studentId, int structureId) {
            return store.values().stream()
                    .filter(p -> p.getStudentId() == studentId && p.getFeeStructureId() == structureId)
                    .toList();
        }

        @Override
        public List<FeePayment> findAll() { return new ArrayList<>(store.values()); }
    }

    public static class InMemoryExaminationDao implements ExaminationDao {
        private final Map<Integer, Examination> store = new LinkedHashMap<>();
        private final AtomicInteger seq = new AtomicInteger(1);

        @Override
        public Examination save(Examination ex) {
            ex.setExamId(seq.getAndIncrement());
            store.put(ex.getExamId(), ex);
            return ex;
        }

        @Override
        public void update(Examination ex) { store.put(ex.getExamId(), ex); }

        @Override
        public void deleteById(Integer id) { store.remove(id); }

        @Override
        public Optional<Examination> findById(Integer id) { return Optional.ofNullable(store.get(id)); }

        @Override
        public Optional<Examination> findByNameCourseYear(String name, int courseId, String year) {
            return store.values().stream()
                    .filter(ex -> ex.getExamName().equalsIgnoreCase(name) && ex.getCourseId() == courseId
                            && ex.getAcademicYear().equalsIgnoreCase(year))
                    .findFirst();
        }

        @Override
        public List<Examination> findByCourse(int courseId) {
            return store.values().stream().filter(ex -> ex.getCourseId() == courseId).toList();
        }

        @Override
        public List<Examination> findAll() { return new ArrayList<>(store.values()); }
    }

    public static class InMemoryResultDao implements ResultDao {
        private final Map<Integer, Result> store = new LinkedHashMap<>();
        private final AtomicInteger seq = new AtomicInteger(1);

        @Override
        public Result save(Result r) {
            r.setResultId(seq.getAndIncrement());
            store.put(r.getResultId(), r);
            return r;
        }

        @Override
        public void update(Result r) { store.put(r.getResultId(), r); }

        @Override
        public void upsertBatch(Connection conn, List<Result> results) {
            for (Result r : results) {
                Optional<Result> existing = findByExamAndStudent(r.getExamId(), r.getStudentId());
                if (existing.isPresent()) {
                    r.setResultId(existing.get().getResultId());
                    store.put(r.getResultId(), r);
                } else {
                    save(r);
                }
            }
        }

        @Override
        public void deleteById(Integer id) { store.remove(id); }

        @Override
        public Optional<Result> findById(Integer id) { return Optional.ofNullable(store.get(id)); }

        @Override
        public Optional<Result> findByExamAndStudent(int examId, int studentId) {
            return store.values().stream()
                    .filter(r -> r.getExamId() == examId && r.getStudentId() == studentId)
                    .findFirst();
        }

        @Override
        public List<Result> findByExam(int examId) {
            return store.values().stream().filter(r -> r.getExamId() == examId).toList();
        }

        @Override
        public List<Result> findByStudent(int studentId) {
            return store.values().stream().filter(r -> r.getStudentId() == studentId).toList();
        }

        @Override
        public List<Result> findAll() { return new ArrayList<>(store.values()); }
    }

    public static class InMemoryNoticeDao implements NoticeDao {
        private final Map<Integer, Notice> store = new LinkedHashMap<>();
        private final AtomicInteger seq = new AtomicInteger(1);

        @Override
        public Notice save(Notice n) {
            n.setNoticeId(seq.getAndIncrement());
            store.put(n.getNoticeId(), n);
            return n;
        }

        @Override
        public void update(Notice n) { store.put(n.getNoticeId(), n); }

        @Override
        public void deleteById(Integer id) { store.remove(id); }

        @Override
        public Optional<Notice> findById(Integer id) { return Optional.ofNullable(store.get(id)); }

        @Override
        public List<Notice> findActiveForRole(NoticeTargetRole role, LocalDate onDate) {
            return store.values().stream()
                    .filter(n -> !onDate.isBefore(n.getPublishDate()) && !onDate.isAfter(n.getExpiryDate()))
                    .filter(n -> n.getTargetRole() == NoticeTargetRole.ALL || n.getTargetRole() == role)
                    .toList();
        }

        @Override
        public List<Notice> findAll() { return new ArrayList<>(store.values()); }
    }
}
