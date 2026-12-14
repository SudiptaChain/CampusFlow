package com.campusflow.view.panels;

import com.campusflow.config.AppConfig;
import com.campusflow.controller.ApplicationContext;
import com.campusflow.model.Enrollment;
import com.campusflow.model.Notice;
import com.campusflow.model.Student;
import com.campusflow.model.dto.AttendanceSummary;
import com.campusflow.model.dto.SemesterResultReport;
import com.campusflow.model.dto.StudentFeeStatus;
import com.campusflow.util.DateUtil;
import com.campusflow.util.SessionManager;
import com.campusflow.util.ThemeUtil;
import com.campusflow.view.components.RefreshablePanel;
import com.campusflow.view.components.StatCard;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.math.BigDecimal;
import java.util.List;

/**
 * Student home dashboard displaying personal attendance, fees, SGPA, courses, and notices.
 */
public class StudentOverviewPanel extends JPanel implements RefreshablePanel {
    private final ApplicationContext ctx;
    private final StatCard coursesCard;
    private final StatCard attendanceCard;
    private final StatCard feeCard;
    private final StatCard resultCard;

    private final DefaultTableModel coursesModel;
    private final DefaultTableModel noticesModel;

    public StudentOverviewPanel(ApplicationContext ctx) {
        this.ctx = ctx;
        setLayout(new BorderLayout(16, 16));
        setBackground(ThemeUtil.BG_CANVAS);
        setBorder(BorderFactory.createEmptyBorder(20, 22, 20, 22));

        JPanel kpiGrid = new JPanel(new GridLayout(1, 4, 16, 16));
        kpiGrid.setOpaque(false);
        coursesCard = new StatCard("Enrolled Courses", "0", "Semester -", ThemeUtil.PRIMARY);
        attendanceCard = new StatCard("Overall Attendance", "0%", "Threshold: 75%", ThemeUtil.SUCCESS);
        feeCard = new StatCard("Pending Fee", "INR 0", "Up to date", ThemeUtil.WARNING);
        resultCard = new StatCard("Current SGPA", "0.00", "Latest semester", ThemeUtil.ACCENT);
        kpiGrid.add(coursesCard);
        kpiGrid.add(attendanceCard);
        kpiGrid.add(feeCard);
        kpiGrid.add(resultCard);
        add(kpiGrid, BorderLayout.NORTH);

        JPanel split = new JPanel(new GridLayout(2, 1, 16, 16));
        split.setOpaque(false);

        JPanel enrolledPanel = new JPanel(new BorderLayout(8, 8));
        enrolledPanel.setBackground(ThemeUtil.BG_CARD);
        enrolledPanel.setBorder(ThemeUtil.cardBorder());
        JLabel eTitle = new JLabel("My Enrolled Courses");
        eTitle.setFont(ThemeUtil.FONT_SUBTITLE);
        enrolledPanel.add(eTitle, BorderLayout.NORTH);

        coursesModel = new DefaultTableModel(new Object[]{"Course Code", "Course Name", "Semester", "Academic Year", "Status"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        JTable coursesTable = new JTable(coursesModel);
        ThemeUtil.styleTable(coursesTable);
        enrolledPanel.add(new JScrollPane(coursesTable), BorderLayout.CENTER);
        split.add(enrolledPanel);

        JPanel noticesPanel = new JPanel(new BorderLayout(8, 8));
        noticesPanel.setBackground(ThemeUtil.BG_CARD);
        noticesPanel.setBorder(ThemeUtil.cardBorder());
        JLabel nTitle = new JLabel("Campus Notices");
        nTitle.setFont(ThemeUtil.FONT_SUBTITLE);
        noticesPanel.add(nTitle, BorderLayout.NORTH);

        noticesModel = new DefaultTableModel(new Object[]{"Title", "Category", "Publish Date", "Expiry Date"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        JTable noticesTable = new JTable(noticesModel);
        ThemeUtil.styleTable(noticesTable);
        noticesPanel.add(new JScrollPane(noticesTable), BorderLayout.CENTER);
        split.add(noticesPanel);

        add(split, BorderLayout.CENTER);
    }

    @Override
    public void refreshData() {
        Student student = SessionManager.getCurrentStudent();
        if (student == null) {
            return;
        }
        try {
            List<Enrollment> enrollments = ctx.getCourseController().getEnrollmentsByStudent(student.getStudentId());
            coursesModel.setRowCount(0);
            for (Enrollment e : enrollments) {
                coursesModel.addRow(new Object[]{
                        e.getCourseCode(), e.getCourseName(), "Sem " + e.getSemester(), e.getAcademicYear(), e.getStatus()
                });
            }
            coursesCard.setData(String.valueOf(enrollments.size()),
                    student.getDepartmentCode() + " | Sem " + student.getCurrentSemester());

            List<AttendanceSummary> summaries = ctx.getAttendanceController().getStudentAttendanceSummaries(student.getStudentId());
            int totalClasses = summaries.stream().mapToInt(AttendanceSummary::getTotalClasses).sum();
            int present = summaries.stream().mapToInt(AttendanceSummary::getPresentCount).sum();
            double pct = totalClasses > 0 ? (present * 100.0) / totalClasses : 0.0;
            attendanceCard.setData(String.format("%.1f%%", pct),
                    "Threshold: " + String.format("%.0f%%", AppConfig.getAttendanceThresholdPercent()));

            List<StudentFeeStatus> feeStatuses = ctx.getFeeController().getStudentFeeStatuses(student.getStudentId());
            BigDecimal pending = feeStatuses.stream()
                    .map(StudentFeeStatus::getPendingAmount)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            feeCard.setData("INR " + String.format("%,.0f", pending),
                    pending.compareTo(BigDecimal.ZERO) > 0 ? "Balance due" : "All fees cleared");

            SemesterResultReport report = ctx.getExamController().generateSemesterReport(
                    student.getStudentId(), student.getCurrentSemester());
            resultCard.setData(String.format("%.2f", report.getSgpa()),
                    "Grade: " + report.getOverallGrade() + " (" + report.getOverallStatus() + ")");

            noticesModel.setRowCount(0);
            for (Notice n : ctx.getNoticeController().getNoticesForCurrentUser()) {
                noticesModel.addRow(new Object[]{
                        (n.isImportant() ? "[IMPORTANT] " : "") + n.getTitle(),
                        n.getCategory(),
                        DateUtil.formatDisplayDate(n.getPublishDate()),
                        DateUtil.formatDisplayDate(n.getExpiryDate())
                });
            }
        } catch (Exception ex) {
            coursesCard.setData("--", ex.getMessage());
        }
    }
}
