package com.campusflow.view.panels;

import com.campusflow.config.AppConfig;
import com.campusflow.controller.ApplicationContext;
import com.campusflow.exception.CampusFlowException;
import com.campusflow.model.Attendance;
import com.campusflow.model.Course;
import com.campusflow.model.Enrollment;
import com.campusflow.model.Student;
import com.campusflow.model.dto.AttendanceSummary;
import com.campusflow.model.enums.AttendanceStatus;
import com.campusflow.model.enums.UserRole;
import com.campusflow.util.DateUtil;
import com.campusflow.util.SessionManager;
import com.campusflow.util.ThemeUtil;
import com.campusflow.view.components.MessageDialog;
import com.campusflow.view.components.RefreshablePanel;

import javax.swing.*;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Handles daily attendance marking, attendance percentage reporting, threshold highlighting, and student history.
 */
public class AttendanceManagementPanel extends JPanel implements RefreshablePanel {
    private final ApplicationContext ctx;
    private final boolean isStaff;

    // Staff controls
    private JComboBox<Course> markCourseCombo;
    private JTextField markDateField;
    private DefaultTableModel markModel;
    private JTable markTable;
    private List<Enrollment> loadedEnrollments = new ArrayList<>();

    private JComboBox<Course> reportCourseCombo;
    private JSpinner thresholdSpinner;
    private DefaultTableModel reportModel;
    private DefaultTableModel alertsModel;

    // Student controls
    private DefaultTableModel studentSummaryModel;
    private DefaultTableModel studentHistoryModel;

    public AttendanceManagementPanel(ApplicationContext ctx) {
        this.ctx = ctx;
        this.isStaff = SessionManager.hasRole(UserRole.ADMIN, UserRole.FACULTY);
        setLayout(new BorderLayout(12, 12));
        setBackground(ThemeUtil.BG_CANVAS);
        setBorder(BorderFactory.createEmptyBorder(18, 22, 18, 22));

        if (isStaff) {
            buildStaffUI();
        } else {
            buildStudentUI();
        }
    }

    private void buildStaffUI() {
        JTabbedPane tabs = new JTabbedPane();
        tabs.setFont(ThemeUtil.FONT_BODY_BOLD);

        // Tab 1: Mark Daily Attendance
        JPanel markPanel = new JPanel(new BorderLayout(12, 12));
        markPanel.setBackground(ThemeUtil.BG_CARD);
        markPanel.setBorder(ThemeUtil.cardBorder());

        JPanel controls = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 6));
        controls.setOpaque(false);
        markCourseCombo = new JComboBox<>();
        markDateField = new JTextField(DateUtil.formatDate(LocalDate.now()), 10);
        JButton loadBtn = ThemeUtil.secondaryButton("Load Students");
        JButton allPresentBtn = ThemeUtil.secondaryButton("Mark All Present");
        JButton saveBtn = ThemeUtil.primaryButton("Save Attendance");

        controls.add(new JLabel("Course:"));
        controls.add(markCourseCombo);
        controls.add(new JLabel("Date (YYYY-MM-DD):"));
        controls.add(markDateField);
        controls.add(loadBtn);
        controls.add(allPresentBtn);
        controls.add(saveBtn);
        markPanel.add(controls, BorderLayout.NORTH);

        markModel = new DefaultTableModel(new Object[]{"Student ID", "Student Name", "Status", "Remarks"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return column == 2 || column == 3;
            }
        };
        markTable = new JTable(markModel);
        ThemeUtil.styleTable(markTable);
        markTable.getColumnModel().getColumn(2).setCellEditor(new DefaultCellEditor(new JComboBox<>(AttendanceStatus.values())));
        markPanel.add(new JScrollPane(markTable), BorderLayout.CENTER);

        loadBtn.addActionListener(e -> loadStudentsForMarking());
        allPresentBtn.addActionListener(e -> {
            for (int i = 0; i < markModel.getRowCount(); i++) {
                markModel.setValueAt(AttendanceStatus.PRESENT, i, 2);
            }
        });
        saveBtn.addActionListener(e -> saveBatchAttendance());

        // Tab 2: Course Attendance Report
        JPanel reportPanel = new JPanel(new BorderLayout(12, 12));
        reportPanel.setBackground(ThemeUtil.BG_CARD);
        reportPanel.setBorder(ThemeUtil.cardBorder());

        JPanel reportBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 6));
        reportBar.setOpaque(false);
        reportCourseCombo = new JComboBox<>();
        thresholdSpinner = new JSpinner(new SpinnerNumberModel(AppConfig.getAttendanceThresholdPercent(), 0.0, 100.0, 5.0));
        JButton genBtn = ThemeUtil.primaryButton("Generate Report");
        reportBar.add(new JLabel("Course:"));
        reportBar.add(reportCourseCombo);
        reportBar.add(new JLabel("Min Threshold (%):"));
        reportBar.add(thresholdSpinner);
        reportBar.add(genBtn);
        reportPanel.add(reportBar, BorderLayout.NORTH);

        reportModel = new DefaultTableModel(
                new Object[]{"Student ID", "Student Name", "Total", "Present", "Absent", "Leave", "Percentage", "Alert"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        JTable reportTable = new JTable(reportModel);
        ThemeUtil.styleTable(reportTable);
        reportTable.setDefaultRenderer(Object.class, new ThresholdHighlightRenderer(7));
        reportPanel.add(new JScrollPane(reportTable), BorderLayout.CENTER);

        genBtn.addActionListener(e -> {
            AppConfig.setAttendanceThresholdPercent((Double) thresholdSpinner.getValue());
            loadCourseReport();
            loadLowAttendanceAlerts();
        });

        // Tab 3: Low Attendance Alerts
        JPanel alertsPanel = new JPanel(new BorderLayout(12, 12));
        alertsPanel.setBackground(ThemeUtil.BG_CARD);
        alertsPanel.setBorder(ThemeUtil.cardBorder());
        JLabel alertTitle = new JLabel("Students Below Configurable Attendance Threshold");
        alertTitle.setFont(ThemeUtil.FONT_SUBTITLE);
        alertsPanel.add(alertTitle, BorderLayout.NORTH);

        alertsModel = new DefaultTableModel(
                new Object[]{"Student ID", "Student Name", "Course", "Present / Total", "Percentage", "Status"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        JTable alertsTable = new JTable(alertsModel);
        ThemeUtil.styleTable(alertsTable);
        alertsTable.setDefaultRenderer(Object.class, new ThresholdHighlightRenderer(5));
        alertsPanel.add(new JScrollPane(alertsTable), BorderLayout.CENTER);

        tabs.addTab("Mark Daily Attendance", markPanel);
        tabs.addTab("Attendance Report", reportPanel);
        tabs.addTab("Low Attendance Alerts", alertsPanel);
        add(tabs, BorderLayout.CENTER);
    }

    private void buildStudentUI() {
        JPanel split = new JPanel(new GridLayout(2, 1, 14, 14));
        split.setOpaque(false);

        JPanel summaryCard = new JPanel(new BorderLayout(8, 8));
        summaryCard.setBackground(ThemeUtil.BG_CARD);
        summaryCard.setBorder(ThemeUtil.cardBorder());
        JLabel sTitle = new JLabel("Course-wise Attendance Summary (Threshold: " + AppConfig.getAttendanceThresholdPercent() + "%)");
        sTitle.setFont(ThemeUtil.FONT_SUBTITLE);
        summaryCard.add(sTitle, BorderLayout.NORTH);

        studentSummaryModel = new DefaultTableModel(
                new Object[]{"Course Code", "Course Name", "Total", "Present", "Absent", "Leave", "Percentage", "Status"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        JTable sTable = new JTable(studentSummaryModel);
        ThemeUtil.styleTable(sTable);
        sTable.setDefaultRenderer(Object.class, new ThresholdHighlightRenderer(7));
        summaryCard.add(new JScrollPane(sTable), BorderLayout.CENTER);

        JPanel historyCard = new JPanel(new BorderLayout(8, 8));
        historyCard.setBackground(ThemeUtil.BG_CARD);
        historyCard.setBorder(ThemeUtil.cardBorder());
        JLabel hTitle = new JLabel("Daily Attendance History");
        hTitle.setFont(ThemeUtil.FONT_SUBTITLE);
        historyCard.add(hTitle, BorderLayout.NORTH);

        studentHistoryModel = new DefaultTableModel(
                new Object[]{"Date", "Course", "Status", "Marked By", "Remarks"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        JTable hTable = new JTable(studentHistoryModel);
        ThemeUtil.styleTable(hTable);
        historyCard.add(new JScrollPane(hTable), BorderLayout.CENTER);

        split.add(summaryCard);
        split.add(historyCard);
        add(split, BorderLayout.CENTER);
    }

    @Override
    public void refreshData() {
        try {
            if (isStaff) {
                List<Course> courses = SessionManager.hasRole(UserRole.FACULTY)
                        ? ctx.getCourseController().getCoursesForCurrentFaculty()
                        : ctx.getCourseController().getAllCourses();

                markCourseCombo.removeAllItems();
                reportCourseCombo.removeAllItems();
                for (Course c : courses) {
                    markCourseCombo.addItem(c);
                    reportCourseCombo.addItem(c);
                }
                thresholdSpinner.setValue(AppConfig.getAttendanceThresholdPercent());
                loadStudentsForMarking();
                loadCourseReport();
                loadLowAttendanceAlerts();
            } else {
                Student student = SessionManager.getCurrentStudent();
                if (student == null) return;
                studentSummaryModel.setRowCount(0);
                for (AttendanceSummary s : ctx.getAttendanceController().getStudentAttendanceSummaries(student.getStudentId())) {
                    studentSummaryModel.addRow(new Object[]{
                            s.getCourseCode(), s.getCourseName(), s.getTotalClasses(), s.getPresentCount(),
                            s.getAbsentCount(), s.getLeaveCount(), String.format("%.2f%%", s.getAttendancePercentage()),
                            s.isBelowThreshold() ? "BELOW THRESHOLD" : "OK"
                    });
                }
                studentHistoryModel.setRowCount(0);
                for (Attendance a : ctx.getAttendanceController().getStudentAttendanceHistory(student.getStudentId())) {
                    studentHistoryModel.addRow(new Object[]{
                            DateUtil.formatDisplayDate(a.getAttendanceDate()),
                            a.getCourseCode() + " - " + a.getCourseName(),
                            a.getStatus(),
                            a.getMarkedByName() != null ? a.getMarkedByName() : "System",
                            a.getRemarks() != null ? a.getRemarks() : ""
                    });
                }
            }
        } catch (CampusFlowException ex) {
            MessageDialog.showError(this, ex.getMessage());
        }
    }

    private void loadStudentsForMarking() {
        Course selected = (Course) markCourseCombo.getSelectedItem();
        if (selected == null) {
            markModel.setRowCount(0);
            return;
        }
        try {
            LocalDate date = DateUtil.parseDate(markDateField.getText().trim(), "Attendance date");
            loadedEnrollments = ctx.getCourseController().getEnrollmentsByCourse(selected.getCourseId());
            List<Attendance> existing = ctx.getAttendanceController().getAttendanceByCourseAndDate(selected.getCourseId(), date);
            Map<Integer, Attendance> existingMap = new HashMap<>();
            for (Attendance a : existing) {
                existingMap.put(a.getStudentId(), a);
            }

            markModel.setRowCount(0);
            for (Enrollment en : loadedEnrollments) {
                Attendance prior = existingMap.get(en.getStudentId());
                markModel.addRow(new Object[]{
                        en.getStudentCode(),
                        en.getStudentName(),
                        prior != null ? prior.getStatus() : AttendanceStatus.PRESENT,
                        prior != null && prior.getRemarks() != null ? prior.getRemarks() : ""
                });
            }
        } catch (CampusFlowException ex) {
            MessageDialog.showError(this, ex.getMessage());
        }
    }

    private void saveBatchAttendance() {
        if (markTable.isEditing()) {
            markTable.getCellEditor().stopCellEditing();
        }
        Course selected = (Course) markCourseCombo.getSelectedItem();
        if (selected == null || loadedEnrollments.isEmpty()) {
            MessageDialog.showWarning(this, "No enrolled students loaded for attendance.");
            return;
        }
        try {
            LocalDate date = DateUtil.parseDate(markDateField.getText().trim(), "Attendance date");
            List<Attendance> records = new ArrayList<>();
            for (int i = 0; i < loadedEnrollments.size(); i++) {
                Enrollment en = loadedEnrollments.get(i);
                AttendanceStatus status = (AttendanceStatus) markModel.getValueAt(i, 2);
                String remarks = (String) markModel.getValueAt(i, 3);
                Attendance a = new Attendance();
                a.setStudentId(en.getStudentId());
                a.setStatus(status);
                a.setRemarks(remarks);
                records.add(a);
            }
            ctx.getAttendanceController().markBatchAttendance(selected.getCourseId(), date, records);
            MessageDialog.showSuccess(this, "Attendance saved for " + records.size() + " student(s).");
            loadCourseReport();
            loadLowAttendanceAlerts();
        } catch (CampusFlowException ex) {
            MessageDialog.showError(this, ex.getMessage());
        }
    }

    private void loadCourseReport() {
        Course selected = (Course) reportCourseCombo.getSelectedItem();
        if (selected == null) {
            reportModel.setRowCount(0);
            return;
        }
        try {
            reportModel.setRowCount(0);
            for (AttendanceSummary s : ctx.getAttendanceController().getCourseAttendanceReport(selected.getCourseId())) {
                reportModel.addRow(new Object[]{
                        s.getStudentCode(), s.getStudentName(), s.getTotalClasses(), s.getPresentCount(),
                        s.getAbsentCount(), s.getLeaveCount(),
                        String.format("%.2f%%", s.getAttendancePercentage()),
                        s.isBelowThreshold() ? "BELOW THRESHOLD" : "OK"
                });
            }
        } catch (CampusFlowException ex) {
            MessageDialog.showError(this, ex.getMessage());
        }
    }

    private void loadLowAttendanceAlerts() {
        try {
            alertsModel.setRowCount(0);
            for (AttendanceSummary s : ctx.getAttendanceController().getLowAttendanceAlerts()) {
                alertsModel.addRow(new Object[]{
                        s.getStudentCode(),
                        s.getStudentName(),
                        s.getCourseCode() + " - " + s.getCourseName(),
                        s.getPresentCount() + " / " + s.getTotalClasses(),
                        String.format("%.2f%%", s.getAttendancePercentage()),
                        "BELOW THRESHOLD"
                });
            }
        } catch (CampusFlowException ex) {
            MessageDialog.showError(this, ex.getMessage());
        }
    }

    private static class ThresholdHighlightRenderer extends DefaultTableCellRenderer {
        private final int statusColumn;

        ThresholdHighlightRenderer(int statusColumn) {
            this.statusColumn = statusColumn;
        }

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                       boolean hasFocus, int row, int column) {
            Component comp = super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
            if (!isSelected) {
                Object statusVal = table.getModel().getValueAt(row, statusColumn);
                if ("BELOW THRESHOLD".equals(String.valueOf(statusVal))) {
                    comp.setBackground(ThemeUtil.DANGER_BG);
                    comp.setForeground(ThemeUtil.DANGER);
                } else {
                    comp.setBackground(Color.WHITE);
                    comp.setForeground(ThemeUtil.TEXT_PRIMARY);
                }
            }
            return comp;
        }
    }
}
