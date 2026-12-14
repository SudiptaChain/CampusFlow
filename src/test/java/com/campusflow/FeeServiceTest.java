package com.campusflow;

import com.campusflow.InMemoryTestSupport.*;
import com.campusflow.exception.CampusFlowException;
import com.campusflow.exception.ValidationException;
import com.campusflow.model.Department;
import com.campusflow.model.FeePayment;
import com.campusflow.model.FeeStructure;
import com.campusflow.model.Student;
import com.campusflow.model.dto.FeeSummary;
import com.campusflow.model.dto.StudentFeeStatus;
import com.campusflow.model.enums.PaymentMode;
import com.campusflow.model.enums.PaymentStatus;
import com.campusflow.service.FeeService;
import com.campusflow.service.impl.FeeServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

class FeeServiceTest {
    private FeeService feeService;
    private Student student;
    private FeeStructure structure;

    @BeforeEach
    void setUp() throws CampusFlowException {
        InMemoryDepartmentDao deptDao = new InMemoryDepartmentDao();
        InMemoryStudentDao studentDao = new InMemoryStudentDao();
        feeService = new FeeServiceImpl(
                new InMemoryFeeStructureDao(), new InMemoryFeePaymentDao(),
                studentDao, deptDao, InMemoryTestSupport.NO_OP_TX);

        Department d = new Department();
        d.setDepartmentCode("CSE");
        d.setDepartmentName("Computer Science");
        d = deptDao.save(d);

        student = new Student();
        student.setStudentCode("CF-2025-CSE-001");
        student.setFullName("Aarav Mehta");
        student.setDepartmentId(d.getDepartmentId());
        student.setDepartmentName(d.getDepartmentName());
        student.setCurrentSemester(3);
        student = studentDao.save(student);

        FeeStructure fs = new FeeStructure();
        fs.setDepartmentId(d.getDepartmentId());
        fs.setSemester(3);
        fs.setAcademicYear("2026-2027");
        fs.setTuitionFee(new BigDecimal("40000.00"));
        fs.setLabFee(new BigDecimal("5000.00"));
        fs.setLibraryFee(new BigDecimal("2000.00"));
        fs.setExamFee(new BigDecimal("2000.00"));
        fs.setOtherFee(new BigDecimal("1000.00"));
        fs.setDueDate(LocalDate.now().plusDays(15));
        structure = feeService.saveFeeStructure(fs);
    }

    @Test
    void shouldCalculatePartialAndPaidFeeStatusesAndReceipt() throws CampusFlowException {
        assertEquals(new BigDecimal("50000.00"), structure.getTotalAmount());

        FeePayment p1 = feeService.recordPayment(
                student.getStudentId(), structure.getFeeStructureId(),
                new BigDecimal("20000.00"), LocalDate.now(), PaymentMode.CASH, "", "First part", 1);
        assertEquals(PaymentStatus.PARTIAL, p1.getStatus());
        assertTrue(p1.getReceiptNumber().startsWith("RCP-"));

        StudentFeeStatus midStatus = feeService.getStudentFeeStatuses(student.getStudentId()).get(0);
        assertEquals(new BigDecimal("30000.00"), midStatus.getPendingAmount());
        assertEquals(PaymentStatus.PARTIAL, midStatus.getStatus());

        FeePayment p2 = feeService.recordPayment(
                student.getStudentId(), structure.getFeeStructureId(),
                new BigDecimal("30000.00"), LocalDate.now(), PaymentMode.BANK_TRANSFER, "TXN-1234", "Final part", 1);
        assertEquals(PaymentStatus.PAID, p2.getStatus());

        FeeSummary summary = feeService.getOverallFeeSummary();
        assertEquals(new BigDecimal("50000.00"), summary.getTotalCollected());
        assertEquals(new BigDecimal("0.00"), summary.getTotalPending());
        assertTrue(feeService.generateTextReceipt(p2).contains(p2.getReceiptNumber()));
    }

    @Test
    void shouldRejectOverpayment() {
        assertThrows(ValidationException.class, () ->
                feeService.recordPayment(student.getStudentId(), structure.getFeeStructureId(),
                        new BigDecimal("60000.00"), LocalDate.now(), PaymentMode.CASH, "", "", 1));
    }
}
