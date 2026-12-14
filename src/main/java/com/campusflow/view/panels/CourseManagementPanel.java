package com.campusflow.view.panels;

import com.campusflow.config.AppConfig;
import com.campusflow.controller.ApplicationContext;
import com.campusflow.exception.CampusFlowException;
import com.campusflow.model.Course;
import com.campusflow.model.Department;
import com.campusflow.model.Enrollment;
import com.campusflow.model.Faculty;
import com.campusflow.model.Student;
import com.campusflow.model.enums.UserRole;
import com.campusflow.util.DateUtil;
import com.campusflow.util.SessionManager;
import com.campusflow.util.ThemeUtil;
import com.campusflow.view.components.MessageDialog;
import com.campusflow.view.components.RefreshablePanel;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;

/**
 * Manages courses, faculty assignments, and student enrollments across roles.
 */
public class CourseManagementPanel extends JPanel implements RefreshablePanel {
    private final ApplicationContext ctx;
    private final JTextField searchField;
    private final DefaultTableModel tableModel;
    private final JTable table;

    private List<Course> courses = new ArrayList<>();
    private List<Department> departments = new ArrayList<>();
    private List<Faculty> facultyList = new ArrayList<>();

    public CourseManagementPanel(ApplicationContext ctx) {
        this.ctx = ctx;
        setLayout(new BorderLayout(14, 14));
        setBackground(ThemeUtil.BG_CANVAS);
        setBorder(BorderFactory.createEmptyBorder(18, 22, 18, 22));

        JPanel topCard = new JPanel(new BorderLayout(12, 10));
        topCard.setBackground(ThemeUtil.BG_CARD);
        topCard.setBorder(ThemeUtil.cardBorder());

        JPanel searchBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        searchBar.setOpaque(false);
        searchField = new JTextField(22);
        searchField.setFont(ThemeUtil.FONT_BODY);
        JButton searchBtn = ThemeUtil.secondaryButton("Search");
        JButton resetBtn = ThemeUtil.secondaryButton("Reset");
        searchBar.add(new JLabel("Search Courses:"));
        searchBar.add(searchField);
        searchBar.add(searchBtn);
        searchBar.add(resetBtn);

        JPanel actionsBar = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actionsBar.setOpaque(false);

        if (SessionManager.hasRole(UserRole.ADMIN)) {
            JButton addBtn = ThemeUtil.primaryButton("+ Add Course");
            JButton editBtn = ThemeUtil.secondaryButton("Edit");
            JButton enrollBtn = ThemeUtil.secondaryButton("Manage Enrollments");
            JButton deleteBtn = ThemeUtil.dangerButton("Delete");

            addBtn.addActionListener(e -> openCourseDialog(null));
            editBtn.addActionListener(e -> {
                Course c = getSelectedCourse();
                if (c != null) openCourseDialog(c);
            });
            enrollBtn.addActionListener(e -> {
                Course c = getSelectedCourse();
                if (c != null) openEnrollmentsDialog(c);
            });
            deleteBtn.addActionListener(e -> deleteSelected());

            actionsBar.add(addBtn);
            actionsBar.add(editBtn);
            actionsBar.add(enrollBtn);
            actionsBar.add(deleteBtn);
        } else if (SessionManager.hasRole(UserRole.FACULTY)) {
            JButton viewStudentsBtn = ThemeUtil.primaryButton("View Enrolled Students");
            viewStudentsBtn.addActionListener(e -> {
                Course c = getSelectedCourse();
                if (c != null) openEnrollmentsDialog(c);
            });
            actionsBar.add(viewStudentsBtn);
        }

        topCard.add(searchBar, BorderLayout.WEST);
        topCard.add(actionsBar, BorderLayout.EAST);
        add(topCard, BorderLayout.NORTH);

        JPanel tableCard = new JPanel(new BorderLayout());
        tableCard.setBackground(ThemeUtil.BG_CARD);
        tableCard.setBorder(ThemeUtil.cardBorder());

        tableModel = new DefaultTableModel(
                new Object[]{"Code", "Course Name", "Department", "Semester", "Credits", "Max/Pass Marks", "Assigned Faculty"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        table = new JTable(tableModel);
        ThemeUtil.styleTable(table);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tableCard.add(new JScrollPane(table), BorderLayout.CENTER);
        add(tableCard, BorderLayout.CENTER);

        searchBtn.addActionListener(e -> search());
        searchField.addActionListener(e -> search());
        resetBtn.addActionListener(e -> {
            searchField.setText("");
            refreshData();
        });
    }

    @Override
    public void refreshData() {
        try {
            if (SessionManager.hasRole(UserRole.STUDENT) && SessionManager.getCurrentStudent() != null) {
                List<Enrollment> mine = ctx.getCourseController().getEnrollmentsByStudent(
                        SessionManager.getCurrentStudent().getStudentId());
                List<Course> all = ctx.getCourseController().getAllCourses();
                courses = all.stream()
                        .filter(c -> mine.stream().anyMatch(e -> e.getCourseId() == c.getCourseId()))
                        .toList();
            } else if (SessionManager.hasRole(UserRole.FACULTY)) {
                courses = ctx.getCourseController().getCoursesForCurrentFaculty();
            } else {
                departments = ctx.getDepartmentController().getAllDepartments();
                facultyList = ctx.getFacultyController().getAllFaculty();
                courses = ctx.getCourseController().getAllCourses();
            }
            populateTable(courses);
        } catch (CampusFlowException ex) {
            MessageDialog.showError(this, ex.getMessage());
        }
    }

    private void search() {
        try {
            String kw = searchField.getText().trim().toLowerCase();
            if (SessionManager.hasRole(UserRole.ADMIN)) {
                courses = ctx.getCourseController().searchCourses(kw);
                populateTable(courses);
            } else {
                refreshData();
                List<Course> filtered = courses.stream()
                        .filter(c -> c.getCourseCode().toLowerCase().contains(kw)
                                || c.getCourseName().toLowerCase().contains(kw))
                        .toList();
                courses = filtered;
                populateTable(filtered);
            }
        } catch (CampusFlowException ex) {
            MessageDialog.showError(this, ex.getMessage());
        }
    }

    private void populateTable(List<Course> list) {
        tableModel.setRowCount(0);
        for (Course c : list) {
            tableModel.addRow(new Object[]{
                    c.getCourseCode(),
                    c.getCourseName(),
                    c.getDepartmentCode() != null ? c.getDepartmentCode() : c.getDepartmentName(),
                    "Sem " + c.getSemester(),
                    c.getCredits(),
                    c.getMaxMarks() + " / " + c.getPassMarks(),
                    c.getFacultyName() != null ? c.getFacultyName() : "Unassigned"
            });
        }
    }

    private Course getSelectedCourse() {
        int row = table.getSelectedRow();
        if (row < 0 || row >= courses.size()) {
            MessageDialog.showWarning(this, "Please select a course.");
            return null;
        }
        return courses.get(row);
    }

    private void deleteSelected() {
        Course c = getSelectedCourse();
        if (c == null) return;
        if (MessageDialog.confirmDelete(this, "course " + c.getDisplayTitle())) {
            try {
                ctx.getCourseController().deleteCourse(c.getCourseId());
                MessageDialog.showSuccess(this, "Course deleted.");
                refreshData();
            } catch (CampusFlowException ex) {
                MessageDialog.showError(this, ex.getMessage());
            }
        }
    }

    private void openCourseDialog(Course existing) {
        boolean isEdit = existing != null;
        JDialog dialog = new JDialog(SwingUtilities.getWindowAncestor(this),
                isEdit ? "Edit Course" : "Add Course", Dialog.ModalityType.APPLICATION_MODAL);
        dialog.setSize(480, 440);
        dialog.setLocationRelativeTo(this);

        JPanel form = new JPanel(new GridBagLayout());
        form.setBackground(Color.WHITE);
        form.setBorder(BorderFactory.createEmptyBorder(16, 20, 16, 20));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(5, 6, 5, 6);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        JTextField codeField = new JTextField(isEdit ? existing.getCourseCode() : "", 18);
        JTextField nameField = new JTextField(isEdit ? existing.getCourseName() : "", 18);
        JComboBox<Department> deptCombo = new JComboBox<>(departments.toArray(new Department[0]));
        if (isEdit) {
            for (int i = 0; i < departments.size(); i++) {
                if (departments.get(i).getDepartmentId() == existing.getDepartmentId()) {
                    deptCombo.setSelectedIndex(i);
                    break;
                }
            }
        }

        JComboBox<Object> facultyCombo = new JComboBox<>();
        facultyCombo.addItem("-- Unassigned --");
        for (Faculty f : facultyList) {
            facultyCombo.addItem(f);
            if (isEdit && existing.getFacultyId() != null && existing.getFacultyId() == f.getFacultyId()) {
                facultyCombo.setSelectedItem(f);
            }
        }

        JSpinner semSpinner = new JSpinner(new SpinnerNumberModel(isEdit ? existing.getSemester() : 1, 1, 8, 1));
        JSpinner creditsSpinner = new JSpinner(new SpinnerNumberModel(isEdit ? existing.getCredits() : 4, 1, 10, 1));
        JSpinner maxMarksSpinner = new JSpinner(new SpinnerNumberModel(isEdit ? existing.getMaxMarks() : 100, 10, 500, 5));
        JSpinner passMarksSpinner = new JSpinner(new SpinnerNumberModel(isEdit ? existing.getPassMarks() : 40, 0, 500, 5));
        JTextField descField = new JTextField(isEdit && existing.getDescription() != null ? existing.getDescription() : "", 18);

        int r = 0;
        addRow(form, gbc, r++, "Course Code *:", codeField);
        addRow(form, gbc, r++, "Course Name *:", nameField);
        addRow(form, gbc, r++, "Department *:", deptCombo);
        addRow(form, gbc, r++, "Assign Faculty:", facultyCombo);
        addRow(form, gbc, r++, "Semester (1-8) *:", semSpinner);
        addRow(form, gbc, r++, "Credits (1-10) *:", creditsSpinner);
        addRow(form, gbc, r++, "Max Marks:", maxMarksSpinner);
        addRow(form, gbc, r++, "Pass Marks:", passMarksSpinner);
        addRow(form, gbc, r++, "Description:", descField);

        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 10));
        footer.setBackground(Color.WHITE);
        JButton cancelBtn = ThemeUtil.secondaryButton("Cancel");
        JButton saveBtn = ThemeUtil.primaryButton(isEdit ? "Update" : "Create Course");
        cancelBtn.addActionListener(e -> dialog.dispose());
        saveBtn.addActionListener(e -> {
            try {
                Department dept = (Department) deptCombo.getSelectedItem();
                if (dept == null) {
                    MessageDialog.showError(dialog, "Please select a department.");
                    return;
                }
                Course c = isEdit ? existing : new Course();
                c.setCourseCode(codeField.getText().trim());
                c.setCourseName(nameField.getText().trim());
                c.setDepartmentId(dept.getDepartmentId());
                Object facObj = facultyCombo.getSelectedItem();
                c.setFacultyId(facObj instanceof Faculty ? ((Faculty) facObj).getFacultyId() : null);
                c.setSemester((Integer) semSpinner.getValue());
                c.setCredits((Integer) creditsSpinner.getValue());
                c.setMaxMarks((Integer) maxMarksSpinner.getValue());
                c.setPassMarks((Integer) passMarksSpinner.getValue());
                c.setDescription(descField.getText().trim());

                if (isEdit) {
                    ctx.getCourseController().updateCourse(c);
                    MessageDialog.showSuccess(dialog, "Course updated.");
                } else {
                    ctx.getCourseController().createCourse(c);
                    MessageDialog.showSuccess(dialog, "Course created.");
                }
                dialog.dispose();
                refreshData();
            } catch (CampusFlowException ex) {
                MessageDialog.showError(dialog, ex.getMessage());
            }
        });
        footer.add(cancelBtn);
        footer.add(saveBtn);

        dialog.setLayout(new BorderLayout());
        dialog.add(form, BorderLayout.CENTER);
        dialog.add(footer, BorderLayout.SOUTH);
        dialog.setVisible(true);
    }

    private void openEnrollmentsDialog(Course course) {
        JDialog dialog = new JDialog(SwingUtilities.getWindowAncestor(this),
                "Enrollments - " + course.getDisplayTitle(), Dialog.ModalityType.APPLICATION_MODAL);
        dialog.setSize(680, 440);
        dialog.setLocationRelativeTo(this);
        dialog.setLayout(new BorderLayout(10, 10));

        DefaultTableModel enrollModel = new DefaultTableModel(
                new Object[]{"Enrollment ID", "Student ID", "Student Name", "Academic Year", "Date", "Status"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        JTable enrollTable = new JTable(enrollModel);
        ThemeUtil.styleTable(enrollTable);

        Runnable reload = () -> {
            try {
                enrollModel.setRowCount(0);
                for (Enrollment en : ctx.getCourseController().getEnrollmentsByCourse(course.getCourseId())) {
                    enrollModel.addRow(new Object[]{
                            en.getEnrollmentId(), en.getStudentCode(), en.getStudentName(),
                            en.getAcademicYear(), DateUtil.formatDisplayDate(en.getEnrollmentDate()), en.getStatus()
                    });
                }
            } catch (CampusFlowException ex) {
                MessageDialog.showError(dialog, ex.getMessage());
            }
        };
        reload.run();

        if (SessionManager.hasRole(UserRole.ADMIN)) {
            JPanel enrollBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 8));
            enrollBar.setBackground(Color.WHITE);
            JComboBox<Student> studentCombo = new JComboBox<>();
            try {
                for (Student s : ctx.getStudentController().getAllStudents()) {
                    studentCombo.addItem(s);
                }
            } catch (CampusFlowException ignored) {
            }
            JTextField yearField = new JTextField(AppConfig.getCurrentAcademicYear(), 10);
            JButton enrollBtn = ThemeUtil.primaryButton("Enroll Student");
            JButton removeBtn = ThemeUtil.dangerButton("Drop Selected");

            enrollBtn.addActionListener(e -> {
                Student s = (Student) studentCombo.getSelectedItem();
                if (s == null) return;
                try {
                    ctx.getCourseController().enrollStudent(s.getStudentId(), course.getCourseId(), yearField.getText().trim());
                    reload.run();
                } catch (CampusFlowException ex) {
                    MessageDialog.showError(dialog, ex.getMessage());
                }
            });

            removeBtn.addActionListener(e -> {
                int row = enrollTable.getSelectedRow();
                if (row < 0) return;
                int enrollmentId = (Integer) enrollModel.getValueAt(row, 0);
                if (MessageDialog.confirmDelete(dialog, "this course enrollment")) {
                    try {
                        ctx.getCourseController().removeEnrollment(enrollmentId);
                        reload.run();
                    } catch (CampusFlowException ex) {
                        MessageDialog.showError(dialog, ex.getMessage());
                    }
                }
            });

            enrollBar.add(new JLabel("Student:"));
            enrollBar.add(studentCombo);
            enrollBar.add(new JLabel("Year:"));
            enrollBar.add(yearField);
            enrollBar.add(enrollBtn);
            enrollBar.add(removeBtn);
            dialog.add(enrollBar, BorderLayout.NORTH);
        }

        dialog.add(new JScrollPane(enrollTable), BorderLayout.CENTER);
        JButton closeBtn = ThemeUtil.secondaryButton("Close");
        closeBtn.addActionListener(e -> dialog.dispose());
        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        footer.add(closeBtn);
        dialog.add(footer, BorderLayout.SOUTH);
        dialog.setVisible(true);
    }

    private void addRow(JPanel panel, GridBagConstraints gbc, int row, String label, JComponent comp) {
        gbc.gridx = 0; gbc.gridy = row; gbc.weightx = 0.35;
        JLabel l = new JLabel(label);
        l.setFont(ThemeUtil.FONT_BODY_BOLD);
        panel.add(l, gbc);
        gbc.gridx = 1; gbc.weightx = 0.65;
        comp.setFont(ThemeUtil.FONT_BODY);
        panel.add(comp, gbc);
    }
}
