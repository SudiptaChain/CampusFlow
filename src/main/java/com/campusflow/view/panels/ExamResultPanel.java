package com.campusflow.view.panels;

import com.campusflow.config.AppConfig;
import com.campusflow.controller.ApplicationContext;
import com.campusflow.exception.CampusFlowException;
import com.campusflow.model.Course;
import com.campusflow.model.Enrollment;
import com.campusflow.model.Examination;
import com.campusflow.model.Result;
import com.campusflow.model.Student;
import com.campusflow.model.dto.GradingRule;
import com.campusflow.model.dto.SemesterResultReport;
import com.campusflow.model.enums.ExamType;
import com.campusflow.model.enums.UserRole;
import com.campusflow.util.DateUtil;
import com.campusflow.util.SessionManager;
import com.campusflow.util.ThemeUtil;
import com.campusflow.view.components.MessageDialog;
import com.campusflow.view.components.RefreshablePanel;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Manages examination definitions, marks entry, configurable grading rules, and semester result reports.
 */
public class ExamResultPanel extends JPanel implements RefreshablePanel {
    private final ApplicationContext ctx;
    private final boolean isStaff;

    private List<Course> courses = new ArrayList<>();
    private List<Examination> examinations = new ArrayList<>();
    private List<Student> students = new ArrayList<>();

    private DefaultTableModel examModel;
    private JTable examTable;

    private JComboBox<Examination> marksExamCombo;
    private DefaultTableModel marksModel;
    private JTable marksTable;
    private List<Enrollment> loadedEnrollments = new ArrayList<>();

    private JComboBox<Student> reportStudentCombo;
    private JSpinner reportSemSpinner;
    private DefaultTableModel reportModel;
    private JLabel reportSummaryLabel;

    private JTextField gradingRulesField;

    // Student view
    private DefaultTableModel studentResultsModel;

    public ExamResultPanel(ApplicationContext ctx) {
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

        // Tab 1: Examinations
        JPanel examPanel = new JPanel(new BorderLayout(10, 10));
        examPanel.setBackground(ThemeUtil.BG_CARD);
        examPanel.setBorder(ThemeUtil.cardBorder());

        JPanel examBar = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        examBar.setOpaque(false);
        JButton createExamBtn = ThemeUtil.primaryButton("+ Create Examination");
        createExamBtn.addActionListener(e -> openExamDialog());
        examBar.add(createExamBtn);
        if (SessionManager.hasRole(UserRole.ADMIN)) {
            JButton deleteExamBtn = ThemeUtil.dangerButton("Delete");
            deleteExamBtn.addActionListener(e -> deleteSelectedExam());
            examBar.add(deleteExamBtn);
        }
        examPanel.add(examBar, BorderLayout.NORTH);

        examModel = new DefaultTableModel(
                new Object[]{"Exam Name", "Type", "Course", "Semester", "Year", "Date", "Max / Pass Marks"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        examTable = new JTable(examModel);
        ThemeUtil.styleTable(examTable);
        examPanel.add(new JScrollPane(examTable), BorderLayout.CENTER);

        // Tab 2: Enter Marks
        JPanel marksPanel = new JPanel(new BorderLayout(10, 10));
        marksPanel.setBackground(ThemeUtil.BG_CARD);
        marksPanel.setBorder(ThemeUtil.cardBorder());

        JPanel marksBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 4));
        marksBar.setOpaque(false);
        marksExamCombo = new JComboBox<>();
        JButton loadBtn = ThemeUtil.secondaryButton("Load Students");
        JButton saveMarksBtn = ThemeUtil.primaryButton("Save Marks & Calculate Grades");
        marksBar.add(new JLabel("Examination:"));
        marksBar.add(marksExamCombo);
        marksBar.add(loadBtn);
        marksBar.add(saveMarksBtn);
        marksPanel.add(marksBar, BorderLayout.NORTH);

        marksModel = new DefaultTableModel(
                new Object[]{"Student ID", "Student Name", "Marks Obtained", "Percentage", "Grade", "Status", "Remarks"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return column == 2 || column == 6;
            }
        };
        marksTable = new JTable(marksModel);
        ThemeUtil.styleTable(marksTable);
        marksPanel.add(new JScrollPane(marksTable), BorderLayout.CENTER);

        loadBtn.addActionListener(e -> loadStudentsForExam());
        saveMarksBtn.addActionListener(e -> saveBatchMarks());

        // Tab 3: Semester Result Report
        JPanel reportPanel = buildSemesterReportPanel(true);

        // Tab 4: Grading Rules Config
        JPanel rulesPanel = new JPanel(new BorderLayout(12, 12));
        rulesPanel.setBackground(ThemeUtil.BG_CARD);
        rulesPanel.setBorder(ThemeUtil.cardBorder());

        JPanel ruleConfigBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 6));
        ruleConfigBar.setOpaque(false);
        gradingRulesField = new JTextField("90:A+:10.0,80:A:9.0,70:B+:8.0,60:B:7.0,50:C:6.0,40:D:5.0,0:F:0.0", 42);
        JButton applyRulesBtn = ThemeUtil.primaryButton("Apply Grading Rules");
        ruleConfigBar.add(new JLabel("Grading Scale (min%:grade:points):"));
        ruleConfigBar.add(gradingRulesField);
        ruleConfigBar.add(applyRulesBtn);

        DefaultTableModel rulesModel = new DefaultTableModel(new Object[]{"Minimum %", "Letter Grade", "Grade Points"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        JTable rulesTable = new JTable(rulesModel);
        ThemeUtil.styleTable(rulesTable);
        Runnable refreshRulesTable = () -> {
            rulesModel.setRowCount(0);
            for (GradingRule gr : AppConfig.getGradingRules()) {
                rulesModel.addRow(new Object[]{gr.getMinPercentage() + "%", gr.getGrade(), gr.getGradePoints()});
            }
        };
        refreshRulesTable.run();

        applyRulesBtn.addActionListener(e -> {
            try {
                List<GradingRule> parsed = AppConfig.parseGradingRules(gradingRulesField.getText().trim());
                if (parsed.isEmpty()) {
                    MessageDialog.showError(this, "Invalid grading rule format.");
                    return;
                }
                AppConfig.setGradingRules(parsed);
                refreshRulesTable.run();
                MessageDialog.showSuccess(this, "Grading rules updated for subsequent evaluations.");
            } catch (Exception ex) {
                MessageDialog.showError(this, "Failed to parse rules: " + ex.getMessage());
            }
        });

        rulesPanel.add(ruleConfigBar, BorderLayout.NORTH);
        rulesPanel.add(new JScrollPane(rulesTable), BorderLayout.CENTER);

        tabs.addTab("Examinations", examPanel);
        tabs.addTab("Enter Marks", marksPanel);
        tabs.addTab("Semester Result Report", reportPanel);
        tabs.addTab("Grading Rules", rulesPanel);
        add(tabs, BorderLayout.CENTER);
    }

    private void buildStudentUI() {
        JTabbedPane tabs = new JTabbedPane();
        tabs.setFont(ThemeUtil.FONT_BODY_BOLD);

        JPanel allResultsPanel = new JPanel(new BorderLayout(10, 10));
        allResultsPanel.setBackground(ThemeUtil.BG_CARD);
        allResultsPanel.setBorder(ThemeUtil.cardBorder());
        JLabel title = new JLabel("My Examination Results");
        title.setFont(ThemeUtil.FONT_SUBTITLE);
        allResultsPanel.add(title, BorderLayout.NORTH);

        studentResultsModel = new DefaultTableModel(
                new Object[]{"Exam", "Course", "Semester", "Marks", "Percentage", "Grade", "Points", "Status"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        JTable table = new JTable(studentResultsModel);
        ThemeUtil.styleTable(table);
        allResultsPanel.add(new JScrollPane(table), BorderLayout.CENTER);

        tabs.addTab("All Exam Results", allResultsPanel);
        tabs.addTab("Semester Grade Report", buildSemesterReportPanel(false));
        add(tabs, BorderLayout.CENTER);
    }

    private JPanel buildSemesterReportPanel(boolean staffMode) {
        JPanel panel = new JPanel(new BorderLayout(12, 12));
        panel.setBackground(ThemeUtil.BG_CARD);
        panel.setBorder(ThemeUtil.cardBorder());

        JPanel bar = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 4));
        bar.setOpaque(false);
        if (staffMode) {
            reportStudentCombo = new JComboBox<>();
            bar.add(new JLabel("Student:"));
            bar.add(reportStudentCombo);
        }
        reportSemSpinner = new JSpinner(new SpinnerNumberModel(
                !staffMode && SessionManager.getCurrentStudent() != null ? SessionManager.getCurrentStudent().getCurrentSemester() : 3,
                1, 8, 1));
        JButton generateBtn = ThemeUtil.primaryButton("Generate Semester Report");
        bar.add(new JLabel("Semester:"));
        bar.add(reportSemSpinner);
        bar.add(generateBtn);
        panel.add(bar, BorderLayout.NORTH);

        reportModel = new DefaultTableModel(
                new Object[]{"Exam", "Course Code", "Course Name", "Marks / Max", "Percentage", "Grade", "Points", "Status"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        JTable rTable = new JTable(reportModel);
        ThemeUtil.styleTable(rTable);
        panel.add(new JScrollPane(rTable), BorderLayout.CENTER);

        reportSummaryLabel = new JLabel("Select parameters and click Generate Semester Report.");
        reportSummaryLabel.setFont(ThemeUtil.FONT_SECTION);
        reportSummaryLabel.setForeground(ThemeUtil.PRIMARY_DARK);
        panel.add(reportSummaryLabel, BorderLayout.SOUTH);

        generateBtn.addActionListener(e -> loadSemesterReport(staffMode));
        return panel;
    }

    @Override
    public void refreshData() {
        try {
            if (isStaff) {
                courses = SessionManager.hasRole(UserRole.FACULTY)
                        ? ctx.getCourseController().getCoursesForCurrentFaculty()
                        : ctx.getCourseController().getAllCourses();
                List<Examination> allExams = ctx.getExamController().getAllExaminations();
                examinations = SessionManager.hasRole(UserRole.FACULTY)
                        ? allExams.stream().filter(ex -> courses.stream().anyMatch(c -> c.getCourseId() == ex.getCourseId())).toList()
                        : allExams;
                students = ctx.getStudentController().getAllStudents();

                examModel.setRowCount(0);
                marksExamCombo.removeAllItems();
                for (Examination ex : examinations) {
                    marksExamCombo.addItem(ex);
                    examModel.addRow(new Object[]{
                            ex.getExamName(), ex.getExamType(),
                            ex.getCourseCode() + " - " + ex.getCourseName(),
                            "Sem " + ex.getSemester(), ex.getAcademicYear(),
                            DateUtil.formatDisplayDate(ex.getExamDate()),
                            ex.getMaxMarks() + " / " + ex.getPassMarks()
                    });
                }

                reportStudentCombo.removeAllItems();
                for (Student s : students) {
                    reportStudentCombo.addItem(s);
                }
                loadStudentsForExam();
            } else {
                Student current = SessionManager.getCurrentStudent();
                if (current == null) return;
                studentResultsModel.setRowCount(0);
                for (Result r : ctx.getExamController().getResultsByStudent(current.getStudentId())) {
                    studentResultsModel.addRow(new Object[]{
                            r.getExamName(),
                            r.getCourseCode() + " - " + r.getCourseName(),
                            "Sem " + r.getSemester(),
                            r.getMarksObtained() + " / " + r.getMaxMarks(),
                            String.format("%.2f%%", r.getPercentage()),
                            r.getGrade(),
                            r.getGradePoints(),
                            r.getResultStatus()
                    });
                }
                loadSemesterReport(false);
            }
        } catch (CampusFlowException ex) {
            MessageDialog.showError(this, ex.getMessage());
        }
    }

    private void loadStudentsForExam() {
        Examination exam = (Examination) marksExamCombo.getSelectedItem();
        if (exam == null) {
            marksModel.setRowCount(0);
            return;
        }
        try {
            loadedEnrollments = ctx.getCourseController().getEnrollmentsByCourse(exam.getCourseId());
            List<Result> existing = ctx.getExamController().getResultsByExam(exam.getExamId());
            Map<Integer, Result> map = new HashMap<>();
            for (Result r : existing) {
                map.put(r.getStudentId(), r);
            }
            marksModel.setRowCount(0);
            for (Enrollment en : loadedEnrollments) {
                Result r = map.get(en.getStudentId());
                marksModel.addRow(new Object[]{
                        en.getStudentCode(),
                        en.getStudentName(),
                        r != null ? r.getMarksObtained() : 0.0,
                        r != null ? String.format("%.2f%%", r.getPercentage()) : "-",
                        r != null ? r.getGrade() : "-",
                        r != null ? r.getResultStatus() : "-",
                        r != null && r.getRemarks() != null ? r.getRemarks() : ""
                });
            }
        } catch (CampusFlowException ex) {
            MessageDialog.showError(this, ex.getMessage());
        }
    }

    private void saveBatchMarks() {
        if (marksTable.isEditing()) {
            marksTable.getCellEditor().stopCellEditing();
        }
        Examination exam = (Examination) marksExamCombo.getSelectedItem();
        if (exam == null || loadedEnrollments.isEmpty()) {
            MessageDialog.showWarning(this, "No students loaded for this examination.");
            return;
        }
        try {
            List<Result> toSave = new ArrayList<>();
            for (int i = 0; i < loadedEnrollments.size(); i++) {
                Enrollment en = loadedEnrollments.get(i);
                double marks = Double.parseDouble(String.valueOf(marksModel.getValueAt(i, 2)));
                String remarks = String.valueOf(marksModel.getValueAt(i, 6));
                Result r = new Result();
                r.setStudentId(en.getStudentId());
                r.setMarksObtained(marks);
                r.setRemarks(remarks);
                toSave.add(r);
            }
            ctx.getExamController().enterBatchResults(exam.getExamId(), toSave);
            MessageDialog.showSuccess(this, "Marks saved and grades calculated successfully.");
            loadStudentsForExam();
        } catch (NumberFormatException nfe) {
            MessageDialog.showError(this, "Marks must be valid numeric values.");
        } catch (CampusFlowException ex) {
            MessageDialog.showError(this, ex.getMessage());
        }
    }

    private void loadSemesterReport(boolean staffMode) {
        try {
            Student student = staffMode
                    ? (Student) reportStudentCombo.getSelectedItem()
                    : SessionManager.getCurrentStudent();
            if (student == null) return;
            int sem = (Integer) reportSemSpinner.getValue();
            SemesterResultReport report = ctx.getExamController().generateSemesterReport(student.getStudentId(), sem);

            reportModel.setRowCount(0);
            for (Result r : report.getResults()) {
                reportModel.addRow(new Object[]{
                        r.getExamName(), r.getCourseCode(), r.getCourseName(),
                        r.getMarksObtained() + " / " + r.getMaxMarks(),
                        String.format("%.2f%%", r.getPercentage()),
                        r.getGrade(), r.getGradePoints(), r.getResultStatus()
                });
            }
            reportSummaryLabel.setText(String.format(
                    "Student: %s (%s) | Total: %.1f / %.1f | Percentage: %.2f%% | SGPA: %.2f | Grade: %s | Result: %s",
                    report.getStudentName(), report.getStudentCode(),
                    report.getTotalMarksObtained(), report.getTotalMaxMarks(),
                    report.getOverallPercentage(), report.getSgpa(),
                    report.getOverallGrade(), report.getOverallStatus()));
        } catch (CampusFlowException ex) {
            MessageDialog.showError(this, ex.getMessage());
        }
    }

    private void deleteSelectedExam() {
        int row = examTable.getSelectedRow();
        if (row < 0 || row >= examinations.size()) {
            MessageDialog.showWarning(this, "Please select an examination.");
            return;
        }
        Examination ex = examinations.get(row);
        if (MessageDialog.confirmDelete(this, "examination " + ex.getDisplayTitle())) {
            try {
                ctx.getExamController().deleteExamination(ex.getExamId());
                refreshData();
            } catch (CampusFlowException err) {
                MessageDialog.showError(this, err.getMessage());
            }
        }
    }

    private void openExamDialog() {
        JDialog dialog = new JDialog(SwingUtilities.getWindowAncestor(this),
                "Create Examination", Dialog.ModalityType.APPLICATION_MODAL);
        dialog.setSize(460, 390);
        dialog.setLocationRelativeTo(this);

        JPanel form = new JPanel(new GridBagLayout());
        form.setBackground(Color.WHITE);
        form.setBorder(BorderFactory.createEmptyBorder(16, 20, 16, 20));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(5, 6, 5, 6);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        JTextField nameField = new JTextField("End-Semester Examination", 18);
        JComboBox<ExamType> typeCombo = new JComboBox<>(ExamType.values());
        JComboBox<Course> courseCombo = new JComboBox<>(courses.toArray(new Course[0]));
        JSpinner semSpinner = new JSpinner(new SpinnerNumberModel(3, 1, 8, 1));
        JTextField yearField = new JTextField(AppConfig.getCurrentAcademicYear(), 14);
        JTextField dateField = new JTextField(DateUtil.formatDate(LocalDate.now()), 14);
        JSpinner maxSpinner = new JSpinner(new SpinnerNumberModel(100.0, 10.0, 500.0, 5.0));
        JSpinner passSpinner = new JSpinner(new SpinnerNumberModel(40.0, 0.0, 500.0, 5.0));

        int r = 0;
        addFormRow(form, gbc, r++, "Exam Name *:", nameField);
        addFormRow(form, gbc, r++, "Exam Type *:", typeCombo);
        addFormRow(form, gbc, r++, "Course *:", courseCombo);
        addFormRow(form, gbc, r++, "Semester (1-8):", semSpinner);
        addFormRow(form, gbc, r++, "Academic Year *:", yearField);
        addFormRow(form, gbc, r++, "Exam Date (YYYY-MM-DD):", dateField);
        addFormRow(form, gbc, r++, "Max Marks:", maxSpinner);
        addFormRow(form, gbc, r++, "Pass Marks:", passSpinner);

        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 10));
        footer.setBackground(Color.WHITE);
        JButton cancelBtn = ThemeUtil.secondaryButton("Cancel");
        JButton saveBtn = ThemeUtil.primaryButton("Create Examination");
        cancelBtn.addActionListener(e -> dialog.dispose());
        saveBtn.addActionListener(e -> {
            try {
                Course course = (Course) courseCombo.getSelectedItem();
                if (course == null) return;
                Examination ex = new Examination();
                ex.setExamName(nameField.getText().trim());
                ex.setExamType((ExamType) typeCombo.getSelectedItem());
                ex.setCourseId(course.getCourseId());
                ex.setSemester((Integer) semSpinner.getValue());
                ex.setAcademicYear(yearField.getText().trim());
                ex.setExamDate(DateUtil.parseDate(dateField.getText().trim(), "Exam date"));
                ex.setMaxMarks((Double) maxSpinner.getValue());
                ex.setPassMarks((Double) passSpinner.getValue());
                ctx.getExamController().createExamination(ex);
                MessageDialog.showSuccess(dialog, "Examination created.");
                dialog.dispose();
                refreshData();
            } catch (CampusFlowException err) {
                MessageDialog.showError(dialog, err.getMessage());
            }
        });
        footer.add(cancelBtn);
        footer.add(saveBtn);

        dialog.setLayout(new BorderLayout());
        dialog.add(form, BorderLayout.CENTER);
        dialog.add(footer, BorderLayout.SOUTH);
        dialog.setVisible(true);
    }

    private void addFormRow(JPanel panel, GridBagConstraints gbc, int row, String label, JComponent comp) {
        gbc.gridx = 0; gbc.gridy = row; gbc.weightx = 0.35;
        JLabel l = new JLabel(label);
        l.setFont(ThemeUtil.FONT_BODY_BOLD);
        panel.add(l, gbc);
        gbc.gridx = 1; gbc.weightx = 0.65;
        comp.setFont(ThemeUtil.FONT_BODY);
        panel.add(comp, gbc);
    }
}
