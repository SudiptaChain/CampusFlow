package com.campusflow.service.impl;

import com.campusflow.config.AppConfig;
import com.campusflow.config.DatabaseConfig;
import com.campusflow.config.TransactionRunner;
import com.campusflow.dao.DepartmentDao;
import com.campusflow.dao.FeePaymentDao;
import com.campusflow.dao.FeeStructureDao;
import com.campusflow.dao.StudentDao;
import com.campusflow.exception.CampusFlowException;
import com.campusflow.exception.DuplicateRecordException;
import com.campusflow.exception.ResourceNotFoundException;
import com.campusflow.exception.ValidationException;
import com.campusflow.model.FeePayment;
import com.campusflow.model.FeeStructure;
import com.campusflow.model.Student;
import com.campusflow.model.dto.FeeSummary;
import com.campusflow.model.dto.StudentFeeStatus;
import com.campusflow.model.enums.PaymentMode;
import com.campusflow.model.enums.PaymentStatus;
import com.campusflow.service.FeeService;
import com.campusflow.util.DateUtil;
import com.campusflow.util.IdGenerator;
import com.campusflow.util.ValidationUtil;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class FeeServiceImpl implements FeeService {
    private final FeeStructureDao feeStructureDao;
    private final FeePaymentDao feePaymentDao;
    private final StudentDao studentDao;
    private final DepartmentDao departmentDao;
    private final TransactionRunner transactionRunner;

    public FeeServiceImpl(FeeStructureDao feeStructureDao, FeePaymentDao feePaymentDao,
                          StudentDao studentDao, DepartmentDao departmentDao) {
        this(feeStructureDao, feePaymentDao, studentDao, departmentDao, DatabaseConfig::executeInTransaction);
    }

    public FeeServiceImpl(FeeStructureDao feeStructureDao, FeePaymentDao feePaymentDao,
                          StudentDao studentDao, DepartmentDao departmentDao,
                          TransactionRunner transactionRunner) {
        this.feeStructureDao = feeStructureDao;
        this.feePaymentDao = feePaymentDao;
        this.studentDao = studentDao;
        this.departmentDao = departmentDao;
        this.transactionRunner = transactionRunner;
    }

    @Override
    public FeeStructure saveFeeStructure(FeeStructure structure) throws CampusFlowException {
        validateStructure(structure);
        departmentDao.findById(structure.getDepartmentId())
                .orElseThrow(() -> new ResourceNotFoundException("Department not found."));

        if (feeStructureDao.findByDeptSemesterYear(
                structure.getDepartmentId(), structure.getSemester(), structure.getAcademicYear()).isPresent()) {
            throw new DuplicateRecordException("A fee structure already exists for this department, semester, and academic year.");
        }

        structure.setTotalAmount(structure.computeTotal());
        ValidationUtil.validatePositiveAmount(structure.getTotalAmount(), "Total fee amount");
        return feeStructureDao.save(structure);
    }

    @Override
    public FeeStructure updateFeeStructure(FeeStructure structure) throws CampusFlowException {
        validateStructure(structure);
        feeStructureDao.findById(structure.getFeeStructureId())
                .orElseThrow(() -> new ResourceNotFoundException("Fee structure not found."));

        Optional<FeeStructure> existing = feeStructureDao.findByDeptSemesterYear(
                structure.getDepartmentId(), structure.getSemester(), structure.getAcademicYear());
        if (existing.isPresent() && existing.get().getFeeStructureId() != structure.getFeeStructureId()) {
            throw new DuplicateRecordException("Another fee structure already exists for this department, semester, and year.");
        }

        structure.setTotalAmount(structure.computeTotal());
        ValidationUtil.validatePositiveAmount(structure.getTotalAmount(), "Total fee amount");
        feeStructureDao.update(structure);
        return structure;
    }

    @Override
    public void deleteFeeStructure(int feeStructureId) throws CampusFlowException {
        feeStructureDao.findById(feeStructureId)
                .orElseThrow(() -> new ResourceNotFoundException("Fee structure not found."));
        feeStructureDao.deleteById(feeStructureId);
    }

    @Override
    public List<FeeStructure> getAllFeeStructures() throws CampusFlowException {
        return feeStructureDao.findAll();
    }

    @Override
    public FeePayment recordPayment(int studentId, int feeStructureId, BigDecimal amount, LocalDate paymentDate,
                                    PaymentMode mode, String transactionRef, String remarks, Integer recordedByUserId)
            throws CampusFlowException {
        Student student = studentDao.findById(studentId)
                .orElseThrow(() -> new ResourceNotFoundException("Student not found."));
        FeeStructure structure = feeStructureDao.findById(feeStructureId)
                .orElseThrow(() -> new ResourceNotFoundException("Fee structure not found."));

        ValidationUtil.validatePositiveAmount(amount, "Payment amount");
        if (mode == null) {
            throw new ValidationException("Payment mode is required.");
        }
        LocalDate effectiveDate = paymentDate != null ? paymentDate : LocalDate.now();

        List<FeePayment> priorPayments = feePaymentDao.findByStudentAndStructure(studentId, feeStructureId);
        BigDecimal alreadyPaid = priorPayments.stream()
                .map(FeePayment::getAmountPaid)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal remainingBalance = structure.getTotalAmount().subtract(alreadyPaid);

        if (remainingBalance.compareTo(BigDecimal.ZERO) <= 0) {
            throw new ValidationException("Fee for this semester is already fully paid.");
        }
        if (amount.compareTo(remainingBalance) > 0) {
            throw new ValidationException("Payment amount (" + amount + ") exceeds pending balance (" + remainingBalance + ").");
        }

        String ref = (transactionRef == null || transactionRef.trim().isEmpty())
                ? IdGenerator.generateTransactionRef()
                : transactionRef.trim().toUpperCase();
        if (feePaymentDao.findByTransactionRef(ref).isPresent()) {
            throw new DuplicateRecordException("Transaction reference '" + ref + "' already exists.");
        }

        String receiptNo = IdGenerator.generateReceiptNumber();
        while (feePaymentDao.findByReceiptNumber(receiptNo).isPresent()) {
            receiptNo = IdGenerator.generateReceiptNumber();
        }

        BigDecimal newTotalPaid = alreadyPaid.add(amount);
        PaymentStatus computedStatus;
        if (newTotalPaid.compareTo(structure.getTotalAmount()) >= 0) {
            computedStatus = PaymentStatus.PAID;
        } else if (structure.getDueDate() != null && effectiveDate.isAfter(structure.getDueDate())) {
            computedStatus = PaymentStatus.OVERDUE;
        } else {
            computedStatus = PaymentStatus.PARTIAL;
        }

        FeePayment payment = new FeePayment();
        payment.setStudentId(studentId);
        payment.setStudentCode(student.getStudentCode());
        payment.setStudentName(student.getFullName());
        payment.setDepartmentName(student.getDepartmentName());
        payment.setSemester(structure.getSemester());
        payment.setFeeStructureId(feeStructureId);
        payment.setStructureTotal(structure.getTotalAmount());
        payment.setAmountPaid(amount);
        payment.setPaymentDate(effectiveDate);
        payment.setPaymentMode(mode);
        payment.setTransactionRef(ref);
        payment.setReceiptNumber(receiptNo);
        payment.setStatus(computedStatus);
        payment.setRemarks(remarks);
        payment.setRecordedByUserId(recordedByUserId);

        return transactionRunner.run(conn -> feePaymentDao.save(conn, payment));
    }

    @Override
    public List<FeePayment> getPaymentsByStudent(int studentId) throws CampusFlowException {
        return feePaymentDao.findByStudent(studentId);
    }

    @Override
    public List<FeePayment> getAllPayments() throws CampusFlowException {
        return feePaymentDao.findAll();
    }

    @Override
    public List<StudentFeeStatus> getAllStudentFeeStatuses() throws CampusFlowException {
        List<Student> students = studentDao.findAll();
        List<FeeStructure> structures = feeStructureDao.findAll();
        List<FeePayment> allPayments = feePaymentDao.findAll();

        List<StudentFeeStatus> statuses = new ArrayList<>();
        for (Student student : students) {
            for (FeeStructure fs : structures) {
                if (fs.getDepartmentId() == student.getDepartmentId() && fs.getSemester() <= student.getCurrentSemester()) {
                    statuses.add(computeStudentFeeStatus(student, fs, allPayments));
                }
            }
        }
        return statuses;
    }

    @Override
    public List<StudentFeeStatus> getStudentFeeStatuses(int studentId) throws CampusFlowException {
        Student student = studentDao.findById(studentId)
                .orElseThrow(() -> new ResourceNotFoundException("Student not found."));
        List<FeeStructure> structures = feeStructureDao.findAll();
        List<FeePayment> studentPayments = feePaymentDao.findByStudent(studentId);

        List<StudentFeeStatus> statuses = new ArrayList<>();
        for (FeeStructure fs : structures) {
            if (fs.getDepartmentId() == student.getDepartmentId() && fs.getSemester() <= student.getCurrentSemester()) {
                statuses.add(computeStudentFeeStatus(student, fs, studentPayments));
            }
        }
        return statuses;
    }

    @Override
    public List<StudentFeeStatus> getPendingAndOverdueFeeStatuses() throws CampusFlowException {
        List<StudentFeeStatus> pending = new ArrayList<>();
        for (StudentFeeStatus sfs : getAllStudentFeeStatuses()) {
            if (sfs.getStatus() != PaymentStatus.PAID) {
                pending.add(sfs);
            }
        }
        return pending;
    }

    @Override
    public FeeSummary getOverallFeeSummary() throws CampusFlowException {
        List<StudentFeeStatus> all = getAllStudentFeeStatuses();
        FeeSummary summary = new FeeSummary();

        BigDecimal expected = BigDecimal.ZERO;
        BigDecimal collected = BigDecimal.ZERO;
        BigDecimal pending = BigDecimal.ZERO;

        for (StudentFeeStatus sfs : all) {
            expected = expected.add(sfs.getTotalFee());
            collected = collected.add(sfs.getPaidAmount());
            pending = pending.add(sfs.getPendingAmount());
            switch (sfs.getStatus()) {
                case PAID -> summary.setPaidStudentsCount(summary.getPaidStudentsCount() + 1);
                case PARTIAL -> summary.setPartialStudentsCount(summary.getPartialStudentsCount() + 1);
                case PENDING -> summary.setPendingStudentsCount(summary.getPendingStudentsCount() + 1);
                case OVERDUE -> summary.setOverdueStudentsCount(summary.getOverdueStudentsCount() + 1);
            }
        }

        summary.setTotalExpected(expected);
        summary.setTotalCollected(collected);
        summary.setTotalPending(pending);
        return summary;
    }

    @Override
    public String generateTextReceipt(FeePayment payment) {
        if (payment == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        sb.append("==========================================================\n");
        sb.append("           ").append(AppConfig.getInstitutionName()).append("\n");
        sb.append("                  OFFICIAL FEE RECEIPT\n");
        sb.append("==========================================================\n");
        sb.append(String.format("Receipt Number   : %s%n", payment.getReceiptNumber()));
        sb.append(String.format("Transaction Ref  : %s%n", payment.getTransactionRef()));
        sb.append(String.format("Payment Date     : %s%n", DateUtil.formatDisplayDate(payment.getPaymentDate())));
        sb.append("----------------------------------------------------------\n");
        sb.append(String.format("Student ID       : %s%n", payment.getStudentCode()));
        sb.append(String.format("Student Name     : %s%n", payment.getStudentName()));
        sb.append(String.format("Department       : %s%n", payment.getDepartmentName() != null ? payment.getDepartmentName() : "-"));
        sb.append(String.format("Semester         : Semester %d%n", payment.getSemester()));
        sb.append("----------------------------------------------------------\n");
        sb.append(String.format("Payment Mode     : %s%n", payment.getPaymentMode()));
        sb.append(String.format("Amount Paid      : INR %.2f%n", payment.getAmountPaid()));
        sb.append(String.format("Payment Status   : %s%n", payment.getStatus()));
        if (payment.getRemarks() != null && !payment.getRemarks().isBlank()) {
            sb.append(String.format("Remarks          : %s%n", payment.getRemarks()));
        }
        sb.append("==========================================================\n");
        sb.append("        Computer-generated receipt - CampusFlow ERP\n");
        sb.append("==========================================================\n");
        return sb.toString();
    }

    private StudentFeeStatus computeStudentFeeStatus(Student student, FeeStructure fs, List<FeePayment> payments) {
        BigDecimal paid = payments.stream()
                .filter(p -> p.getStudentId() == student.getStudentId() && p.getFeeStructureId() == fs.getFeeStructureId())
                .map(FeePayment::getAmountPaid)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal total = fs.getTotalAmount();
        BigDecimal pending = total.subtract(paid).max(BigDecimal.ZERO);

        PaymentStatus status;
        if (pending.compareTo(BigDecimal.ZERO) == 0) {
            status = PaymentStatus.PAID;
        } else if (fs.getDueDate() != null && LocalDate.now().isAfter(fs.getDueDate())) {
            status = PaymentStatus.OVERDUE;
        } else if (paid.compareTo(BigDecimal.ZERO) > 0) {
            status = PaymentStatus.PARTIAL;
        } else {
            status = PaymentStatus.PENDING;
        }

        StudentFeeStatus sfs = new StudentFeeStatus();
        sfs.setStudentId(student.getStudentId());
        sfs.setStudentCode(student.getStudentCode());
        sfs.setStudentName(student.getFullName());
        sfs.setDepartmentName(student.getDepartmentName());
        sfs.setSemester(fs.getSemester());
        sfs.setFeeStructureId(fs.getFeeStructureId());
        sfs.setAcademicYear(fs.getAcademicYear());
        sfs.setTotalFee(total);
        sfs.setPaidAmount(paid);
        sfs.setPendingAmount(pending);
        sfs.setDueDate(fs.getDueDate());
        sfs.setStatus(status);
        return sfs;
    }

    private void validateStructure(FeeStructure fs) throws CampusFlowException {
        if (fs == null) {
            throw new ValidationException("Fee structure cannot be null.");
        }
        ValidationUtil.validateSemester(fs.getSemester());
        fs.setAcademicYear(ValidationUtil.requireNonEmpty(fs.getAcademicYear(), "Academic year"));
        ValidationUtil.validateNonNegativeAmount(fs.getTuitionFee(), "Tuition fee");
        ValidationUtil.validateNonNegativeAmount(fs.getLabFee(), "Lab fee");
        ValidationUtil.validateNonNegativeAmount(fs.getLibraryFee(), "Library fee");
        ValidationUtil.validateNonNegativeAmount(fs.getExamFee(), "Exam fee");
        ValidationUtil.validateNonNegativeAmount(fs.getOtherFee(), "Other fee");
        if (fs.getDueDate() == null) {
            throw new ValidationException("Due date is required.");
        }
    }
}
