package com.campusflow;

import com.campusflow.InMemoryTestSupport.*;
import com.campusflow.exception.CampusFlowException;
import com.campusflow.exception.DuplicateRecordException;
import com.campusflow.model.Department;
import com.campusflow.model.Student;
import com.campusflow.model.enums.Gender;
import com.campusflow.service.StudentService;
import com.campusflow.service.impl.StudentServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

class StudentServiceTest {
    private InMemoryDepartmentDao departmentDao;
    private StudentService studentService;
    private Department cse;

    @BeforeEach
    void setUp() {
        InMemoryStudentDao studentDao = new InMemoryStudentDao();
        InMemoryUserDao userDao = new InMemoryUserDao();
        departmentDao = new InMemoryDepartmentDao();
        studentService = new StudentServiceImpl(studentDao, userDao, departmentDao, InMemoryTestSupport.NO_OP_TX);

        Department d = new Department();
        d.setDepartmentCode("CSE");
        d.setDepartmentName("Computer Science");
        cse = departmentDao.save(d);
    }

    private Student buildSampleStudent(String email, String customCode) {
        Student s = new Student();
        s.setStudentCode(customCode);
        s.setDepartmentId(cse.getDepartmentId());
        s.setFullName("Aarav Mehta");
        s.setEmail(email);
        s.setPhone("+91-9876543210");
        s.setDateOfBirth(LocalDate.of(2005, 5, 10));
        s.setGender(Gender.MALE);
        s.setCurrentSemester(3);
        s.setAdmissionYear(2025);
        return s;
    }

    @Test
    void shouldRegisterStudentAndGenerateUniqueCode() throws CampusFlowException {
        Student saved = studentService.registerStudent(buildSampleStudent("aarav@campusflow.edu", ""), "aarav", "Pass@123");
        assertNotNull(saved.getStudentCode());
        assertTrue(saved.getStudentCode().startsWith("CF-2025-CSE-"));
        assertEquals(1, studentService.getAllStudents().size());
    }

    @Test
    void shouldPreventDuplicateStudentId() throws CampusFlowException {
        studentService.registerStudent(buildSampleStudent("one@campusflow.edu", "CF-2025-CSE-099"), "user1", "Pass@123");
        assertThrows(DuplicateRecordException.class, () ->
                studentService.registerStudent(buildSampleStudent("two@campusflow.edu", "CF-2025-CSE-099"), "user2", "Pass@123"));
    }

    @Test
    void shouldUpdateStudentInformation() throws CampusFlowException {
        Student saved = studentService.registerStudent(buildSampleStudent("aarav@campusflow.edu", ""), "aarav", "Pass@123");
        saved.setFullName("Aarav K. Mehta");
        saved.setCurrentSemester(4);
        Student updated = studentService.updateStudent(saved);
        assertEquals("Aarav K. Mehta", updated.getFullName());
        assertEquals(4, updated.getCurrentSemester());
    }
}
