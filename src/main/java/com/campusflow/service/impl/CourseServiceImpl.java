package com.campusflow.service.impl;

import com.campusflow.dao.CourseDao;
import com.campusflow.dao.DepartmentDao;
import com.campusflow.dao.EnrollmentDao;
import com.campusflow.dao.FacultyDao;
import com.campusflow.dao.StudentDao;
import com.campusflow.exception.CampusFlowException;
import com.campusflow.exception.DuplicateRecordException;
import com.campusflow.exception.ResourceNotFoundException;
import com.campusflow.exception.ValidationException;
import com.campusflow.model.Course;
import com.campusflow.model.Department;
import com.campusflow.model.Enrollment;
import com.campusflow.model.Student;
import com.campusflow.model.enums.EnrollmentStatus;
import com.campusflow.service.CourseService;
import com.campusflow.util.ValidationUtil;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public class CourseServiceImpl implements CourseService {
    private final CourseDao courseDao;
    private final DepartmentDao departmentDao;
    private final FacultyDao facultyDao;
    private final StudentDao studentDao;
    private final EnrollmentDao enrollmentDao;

    public CourseServiceImpl(CourseDao courseDao, DepartmentDao departmentDao, FacultyDao facultyDao,
                             StudentDao studentDao, EnrollmentDao enrollmentDao) {
        this.courseDao = courseDao;
        this.departmentDao = departmentDao;
        this.facultyDao = facultyDao;
        this.studentDao = studentDao;
        this.enrollmentDao = enrollmentDao;
    }

    @Override
    public Course createCourse(Course course) throws CampusFlowException {
        validateCourse(course);
        if (courseDao.findByCourseCode(course.getCourseCode()).isPresent()) {
            throw new DuplicateRecordException("Course code '" + course.getCourseCode() + "' already exists.");
        }
        Department dept = departmentDao.findById(course.getDepartmentId())
                .orElseThrow(() -> new ResourceNotFoundException("Department not found."));
        course.setDepartmentCode(dept.getDepartmentCode());
        course.setDepartmentName(dept.getDepartmentName());

        if (course.getFacultyId() != null) {
            facultyDao.findById(course.getFacultyId())
                    .orElseThrow(() -> new ResourceNotFoundException("Assigned faculty member not found."));
        }
        return courseDao.save(course);
    }

    @Override
    public Course updateCourse(Course course) throws CampusFlowException {
        validateCourse(course);
        courseDao.findById(course.getCourseId())
                .orElseThrow(() -> new ResourceNotFoundException("Course not found."));

        Optional<Course> existingByCode = courseDao.findByCourseCode(course.getCourseCode());
        if (existingByCode.isPresent() && existingByCode.get().getCourseId() != course.getCourseId()) {
            throw new DuplicateRecordException("Course code '" + course.getCourseCode() + "' belongs to another course.");
        }

        departmentDao.findById(course.getDepartmentId())
                .orElseThrow(() -> new ResourceNotFoundException("Department not found."));
        if (course.getFacultyId() != null) {
            facultyDao.findById(course.getFacultyId())
                    .orElseThrow(() -> new ResourceNotFoundException("Assigned faculty member not found."));
        }

        courseDao.update(course);
        return course;
    }

    @Override
    public void deleteCourse(int courseId) throws CampusFlowException {
        courseDao.findById(courseId)
                .orElseThrow(() -> new ResourceNotFoundException("Course not found."));
        courseDao.deleteById(courseId);
    }

    @Override
    public void assignFaculty(int courseId, Integer facultyId) throws CampusFlowException {
        courseDao.findById(courseId)
                .orElseThrow(() -> new ResourceNotFoundException("Course not found."));
        if (facultyId != null) {
            facultyDao.findById(facultyId)
                    .orElseThrow(() -> new ResourceNotFoundException("Faculty member not found."));
        }
        courseDao.assignFaculty(courseId, facultyId);
    }

    @Override
    public List<Course> getAllCourses() throws CampusFlowException {
        return courseDao.findAll();
    }

    @Override
    public List<Course> searchCourses(String keyword) throws CampusFlowException {
        if (keyword == null || keyword.trim().isEmpty()) {
            return courseDao.findAll();
        }
        return courseDao.search(keyword.trim());
    }

    @Override
    public List<Course> getCoursesByFaculty(int facultyId) throws CampusFlowException {
        return courseDao.findByFaculty(facultyId);
    }

    @Override
    public List<Course> getCoursesByDepartment(int departmentId) throws CampusFlowException {
        return courseDao.findByDepartment(departmentId);
    }

    @Override
    public Enrollment enrollStudent(int studentId, int courseId, String academicYear) throws CampusFlowException {
        String cleanYear = ValidationUtil.requireNonEmpty(academicYear, "Academic year");
        Student student = studentDao.findById(studentId)
                .orElseThrow(() -> new ResourceNotFoundException("Student not found."));
        Course course = courseDao.findById(courseId)
                .orElseThrow(() -> new ResourceNotFoundException("Course not found."));

        if (enrollmentDao.findByStudentCourseYear(studentId, courseId, cleanYear).isPresent()) {
            throw new DuplicateRecordException("Student " + student.getStudentCode()
                    + " is already enrolled in " + course.getCourseCode() + " for " + cleanYear + ".");
        }

        Enrollment enrollment = new Enrollment();
        enrollment.setStudentId(studentId);
        enrollment.setStudentCode(student.getStudentCode());
        enrollment.setStudentName(student.getFullName());
        enrollment.setCourseId(courseId);
        enrollment.setCourseCode(course.getCourseCode());
        enrollment.setCourseName(course.getCourseName());
        enrollment.setSemester(course.getSemester());
        enrollment.setAcademicYear(cleanYear);
        enrollment.setEnrollmentDate(LocalDate.now());
        enrollment.setStatus(EnrollmentStatus.ENROLLED);
        return enrollmentDao.save(enrollment);
    }

    @Override
    public void updateEnrollmentStatus(int enrollmentId, EnrollmentStatus status) throws CampusFlowException {
        Enrollment enrollment = enrollmentDao.findById(enrollmentId)
                .orElseThrow(() -> new ResourceNotFoundException("Enrollment not found."));
        enrollment.setStatus(status);
        enrollmentDao.update(enrollment);
    }

    @Override
    public void removeEnrollment(int enrollmentId) throws CampusFlowException {
        enrollmentDao.findById(enrollmentId)
                .orElseThrow(() -> new ResourceNotFoundException("Enrollment not found."));
        enrollmentDao.deleteById(enrollmentId);
    }

    @Override
    public List<Enrollment> getEnrollmentsByCourse(int courseId) throws CampusFlowException {
        return enrollmentDao.findByCourse(courseId);
    }

    @Override
    public List<Enrollment> getEnrollmentsByStudent(int studentId) throws CampusFlowException {
        return enrollmentDao.findByStudent(studentId);
    }

    private void validateCourse(Course c) throws CampusFlowException {
        if (c == null) {
            throw new ValidationException("Course details cannot be null.");
        }
        c.setCourseCode(ValidationUtil.validateCode(c.getCourseCode(), "Course code"));
        c.setCourseName(ValidationUtil.requireNonEmpty(c.getCourseName(), "Course name"));
        ValidationUtil.validateSemester(c.getSemester());
        if (c.getCredits() < 1 || c.getCredits() > 10) {
            throw new ValidationException("Credits must be between 1 and 10.");
        }
        if (c.getMaxMarks() <= 0) {
            throw new ValidationException("Maximum marks must be positive.");
        }
        if (c.getPassMarks() < 0 || c.getPassMarks() > c.getMaxMarks()) {
            throw new ValidationException("Pass marks must be between 0 and maximum marks.");
        }
    }
}
