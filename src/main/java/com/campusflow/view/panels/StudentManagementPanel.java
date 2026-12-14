package com.campusflow.view.panels;

import com.campusflow.controller.ApplicationContext;
import com.campusflow.exception.CampusFlowException;
import com.campusflow.model.Department;
import com.campusflow.model.Student;
import com.campusflow.model.enums.Gender;
import com.campusflow.model.enums.StudentStatus;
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
import java.util.List;

/**
 * Manages student registration, search, profile view, editing, and deletion.
 */
public class StudentManagementPanel extends JPanel implements RefreshablePanel {
    private final ApplicationContext ctx;
    private final JTextField searchField;
    private final JComboBox<String> deptFilterCombo;
    private final DefaultTableModel tableModel;
    private final JTable table;
    private List<Student> currentList = new ArrayList<>();
    private List<Department> departments = new ArrayList<>();

    public StudentManagementPanel(ApplicationContext ctx) {
        this.ctx = ctx;
        setLayout(new BorderLayout(14, 14));
        setBackground(ThemeUtil.BG_CANVAS);
        setBorder(BorderFactory.createEmptyBorder(18, 22, 18, 22));

        // Toolbar card
        JPanel topCard = new JPanel(new BorderLayout(12, 10));
        topCard.setBackground(ThemeUtil.BG_CARD);
        topCard.setBorder(ThemeUtil.cardBorder());

        JPanel searchBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        searchBar.setOpaque(false);
        searchField = new JTextField(22);
        searchField.setFont(ThemeUtil.FONT_BODY);
        deptFilterCombo = new JComboBox<>(new String[]{"All Departments"});
        deptFilterCombo.setFont(ThemeUtil.FONT_BODY);

        JButton searchBtn = ThemeUtil.secondaryButton("Search");
        JButton resetBtn = ThemeUtil.secondaryButton("Reset");
        searchBar.add(new JLabel("Search (ID/Name):"));
        searchBar.add(searchField);
        searchBar.add(new JLabel("Department:"));
        searchBar.add(deptFilterCombo);
        searchBar.add(searchBtn);
        searchBar.add(resetBtn);

        JPanel actionsBar = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actionsBar.setOpaque(false);
        JButton viewBtn = ThemeUtil.secondaryButton("View Profile");
        actionsBar.add(viewBtn);

        if (SessionManager.hasRole(UserRole.ADMIN)) {
            JButton addBtn = ThemeUtil.primaryButton("+ Add Student");
            JButton editBtn = ThemeUtil.secondaryButton("Edit");
            JButton deleteBtn = ThemeUtil.dangerButton("Delete");
            addBtn.addActionListener(e -> openStudentDialog(null));
            editBtn.addActionListener(e -> {
                Student selected = getSelectedStudent();
                if (selected != null) openStudentDialog(selected);
            });
            deleteBtn.addActionListener(e -> deleteSelectedStudent());
            actionsBar.add(addBtn);
            actionsBar.add(editBtn);
            actionsBar.add(deleteBtn);
        }

        topCard.add(searchBar, BorderLayout.WEST);
        topCard.add(actionsBar, BorderLayout.EAST);
        add(topCard, BorderLayout.NORTH);

        // Table card
        JPanel tableCard = new JPanel(new BorderLayout());
        tableCard.setBackground(ThemeUtil.BG_CARD);
        tableCard.setBorder(ThemeUtil.cardBorder());

        tableModel = new DefaultTableModel(
                new Object[]{"Student ID", "Full Name", "Department", "Semester", "Email", "Phone", "Status"}, 0) {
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

        searchBtn.addActionListener(e -> applyFilters());
        searchField.addActionListener(e -> applyFilters());
        deptFilterCombo.addActionListener(e -> applyFilters());
        resetBtn.addActionListener(e -> {
            searchField.setText("");
            if (deptFilterCombo.getItemCount() > 0) deptFilterCombo.setSelectedIndex(0);
            refreshData();
        });
        viewBtn.addActionListener(e -> {
            Student selected = getSelectedStudent();
            if (selected != null) showProfileDialog(selected);
        });
    }

    @Override
    public void refreshData() {
        try {
            departments = ctx.getDepartmentController().getAllDepartments();
            deptFilterCombo.removeAllItems();
            deptFilterCombo.addItem("All Departments");
            for (Department d : departments) {
                deptFilterCombo.addItem(d.getDepartmentCode() + " - " + d.getDepartmentName());
            }
            currentList = ctx.getStudentController().getAllStudents();
            populateTable(currentList);
        } catch (CampusFlowException ex) {
            MessageDialog.showError(this, ex.getMessage());
        }
    }

    private void applyFilters() {
        try {
            String keyword = searchField.getText().trim();
            List<Student> list = ctx.getStudentController().searchStudents(keyword);
            int idx = deptFilterCombo.getSelectedIndex();
            if (idx > 0 && idx - 1 < departments.size()) {
                int deptId = departments.get(idx - 1).getDepartmentId();
                list = list.stream().filter(s -> s.getDepartmentId() == deptId).toList();
            }
            currentList = new ArrayList<>(list);
            populateTable(currentList);
        } catch (CampusFlowException ex) {
            MessageDialog.showError(this, ex.getMessage());
        }
    }

    private void populateTable(List<Student> list) {
        tableModel.setRowCount(0);
        for (Student s : list) {
            tableModel.addRow(new Object[]{
                    s.getStudentCode(),
                    s.getFullName(),
                    s.getDepartmentCode() != null ? s.getDepartmentCode() : s.getDepartmentName(),
                    "Sem " + s.getCurrentSemester(),
                    s.getEmail(),
                    s.getPhone(),
                    s.getStatus()
            });
        }
    }

    private Student getSelectedStudent() {
        int row = table.getSelectedRow();
        if (row < 0 || row >= currentList.size()) {
            MessageDialog.showWarning(this, "Please select a student record from the table.");
            return null;
        }
        return currentList.get(row);
    }

    private void deleteSelectedStudent() {
        Student selected = getSelectedStudent();
        if (selected == null) return;
        if (MessageDialog.confirmDelete(this, "student " + selected.getDisplayTitle())) {
            try {
                ctx.getStudentController().deleteStudent(selected.getStudentId());
                MessageDialog.showSuccess(this, "Student record deleted successfully.");
                refreshData();
            } catch (CampusFlowException ex) {
                MessageDialog.showError(this, ex.getMessage());
            }
        }
    }

    private void showProfileDialog(Student s) {
        JDialog dialog = new JDialog(SwingUtilities.getWindowAncestor(this), "Student Profile", Dialog.ModalityType.APPLICATION_MODAL);
        dialog.setSize(460, 420);
        dialog.setLocationRelativeTo(this);

        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBackground(Color.WHITE);
        panel.setBorder(BorderFactory.createEmptyBorder(18, 22, 18, 22));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(6, 6, 6, 6);
        gbc.anchor = GridBagConstraints.WEST;
        gbc.fill = GridBagConstraints.HORIZONTAL;

        addProfileRow(panel, gbc, 0, "Student ID:", s.getStudentCode());
        addProfileRow(panel, gbc, 1, "Full Name:", s.getFullName());
        addProfileRow(panel, gbc, 2, "Username:", s.getUsername());
        addProfileRow(panel, gbc, 3, "Department:", s.getDepartmentName() + " (" + s.getDepartmentCode() + ")");
        addProfileRow(panel, gbc, 4, "Current Semester:", "Semester " + s.getCurrentSemester());
        addProfileRow(panel, gbc, 5, "Admission Year:", String.valueOf(s.getAdmissionYear()));
        addProfileRow(panel, gbc, 6, "Email:", s.getEmail());
        addProfileRow(panel, gbc, 7, "Phone:", s.getPhone());
        addProfileRow(panel, gbc, 8, "Date of Birth:", DateUtil.formatDisplayDate(s.getDateOfBirth()));
        addProfileRow(panel, gbc, 9, "Gender:", String.valueOf(s.getGender()));
        addProfileRow(panel, gbc, 10, "Address:", s.getAddress() != null ? s.getAddress() : "-");
        addProfileRow(panel, gbc, 11, "Status:", String.valueOf(s.getStatus()));

        JButton closeBtn = ThemeUtil.primaryButton("Close");
        closeBtn.addActionListener(e -> dialog.dispose());
        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        footer.setBackground(Color.WHITE);
        footer.add(closeBtn);

        dialog.setLayout(new BorderLayout());
        dialog.add(panel, BorderLayout.CENTER);
        dialog.add(footer, BorderLayout.SOUTH);
        dialog.setVisible(true);
    }

    private void addProfileRow(JPanel panel, GridBagConstraints gbc, int row, String label, String val) {
        gbc.gridx = 0; gbc.gridy = row; gbc.weightx = 0.35;
        JLabel l = new JLabel(label);
        l.setFont(ThemeUtil.FONT_BODY_BOLD);
        l.setForeground(ThemeUtil.TEXT_SECONDARY);
        panel.add(l, gbc);

        gbc.gridx = 1; gbc.weightx = 0.65;
        JLabel v = new JLabel(val);
        v.setFont(ThemeUtil.FONT_BODY);
        v.setForeground(ThemeUtil.TEXT_PRIMARY);
        panel.add(v, gbc);
    }

    private void openStudentDialog(Student existing) {
        boolean isEdit = existing != null;
        JDialog dialog = new JDialog(SwingUtilities.getWindowAncestor(this),
                isEdit ? "Edit Student" : "Register New Student", Dialog.ModalityType.APPLICATION_MODAL);
        dialog.setSize(520, isEdit ? 520 : 600);
        dialog.setLocationRelativeTo(this);

        JPanel form = new JPanel(new GridBagLayout());
        form.setBackground(Color.WHITE);
        form.setBorder(BorderFactory.createEmptyBorder(16, 20, 16, 20));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(5, 6, 5, 6);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        JTextField codeField = new JTextField(isEdit ? existing.getStudentCode() : "", 20);
        codeField.setEditable(!isEdit);
        if (!isEdit) codeField.setToolTipText("Leave blank to auto-generate unique ID");

        JTextField nameField = new JTextField(isEdit ? existing.getFullName() : "", 20);
        JTextField emailField = new JTextField(isEdit ? existing.getEmail() : "", 20);
        JTextField phoneField = new JTextField(isEdit ? existing.getPhone() : "", 20);
        JTextField dobField = new JTextField(isEdit ? DateUtil.formatDate(existing.getDateOfBirth()) : "2005-01-01", 20);
        JComboBox<Gender> genderCombo = new JComboBox<>(Gender.values());
        if (isEdit) genderCombo.setSelectedItem(existing.getGender());

        JComboBox<Department> deptCombo = new JComboBox<>(departments.toArray(new Department[0]));
        if (isEdit) {
            for (int i = 0; i < departments.size(); i++) {
                if (departments.get(i).getDepartmentId() == existing.getDepartmentId()) {
                    deptCombo.setSelectedIndex(i);
                    break;
                }
            }
        }

        JSpinner semSpinner = new JSpinner(new SpinnerNumberModel(isEdit ? existing.getCurrentSemester() : 1, 1, 8, 1));
        JSpinner yearSpinner = new JSpinner(new SpinnerNumberModel(isEdit ? existing.getAdmissionYear() : LocalDate.now().getYear(), 1995, 2035, 1));
        JTextField addressField = new JTextField(isEdit && existing.getAddress() != null ? existing.getAddress() : "", 20);
        JComboBox<StudentStatus> statusCombo = new JComboBox<>(StudentStatus.values());
        if (isEdit) statusCombo.setSelectedItem(existing.getStatus());

        JTextField usernameField = new JTextField(20);
        JPasswordField passwordField = new JPasswordField(20);

        int r = 0;
        addFormRow(form, gbc, r++, isEdit ? "Student ID:" : "Student ID (optional):", codeField);
        addFormRow(form, gbc, r++, "Full Name *:", nameField);
        addFormRow(form, gbc, r++, "Email *:", emailField);
        addFormRow(form, gbc, r++, "Phone *:", phoneField);
        addFormRow(form, gbc, r++, "DOB (YYYY-MM-DD) *:", dobField);
        addFormRow(form, gbc, r++, "Gender *:", genderCombo);
        addFormRow(form, gbc, r++, "Department *:", deptCombo);
        addFormRow(form, gbc, r++, "Semester (1-8) *:", semSpinner);
        addFormRow(form, gbc, r++, "Admission Year *:", yearSpinner);
        addFormRow(form, gbc, r++, "Address:", addressField);
        addFormRow(form, gbc, r++, "Status:", statusCombo);
        if (!isEdit) {
            addFormRow(form, gbc, r++, "Login Username *:", usernameField);
            addFormRow(form, gbc, r++, "Initial Password *:", passwordField);
        }

        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 10));
        footer.setBackground(Color.WHITE);
        JButton cancelBtn = ThemeUtil.secondaryButton("Cancel");
        JButton saveBtn = ThemeUtil.primaryButton(isEdit ? "Save Changes" : "Register Student");

        cancelBtn.addActionListener(e -> dialog.dispose());
        saveBtn.addActionListener(e -> {
            try {
                Department selectedDept = (Department) deptCombo.getSelectedItem();
                if (selectedDept == null) {
                    MessageDialog.showError(dialog, "Please create a department first.");
                    return;
                }
                Student s = isEdit ? existing : new Student();
                if (!isEdit) s.setStudentCode(codeField.getText().trim());
                s.setFullName(nameField.getText().trim());
                s.setEmail(emailField.getText().trim());
                s.setPhone(phoneField.getText().trim());
                s.setDateOfBirth(DateUtil.parseDate(dobField.getText().trim(), "Date of birth"));
                s.setGender((Gender) genderCombo.getSelectedItem());
                s.setDepartmentId(selectedDept.getDepartmentId());
                s.setCurrentSemester((Integer) semSpinner.getValue());
                s.setAdmissionYear((Integer) yearSpinner.getValue());
                s.setAddress(addressField.getText().trim());
                s.setStatus((StudentStatus) statusCombo.getSelectedItem());

                if (isEdit) {
                    ctx.getStudentController().updateStudent(s);
                    MessageDialog.showSuccess(dialog, "Student updated successfully.");
                } else {
                    Student saved = ctx.getStudentController().registerStudent(
                            s, usernameField.getText().trim(), new String(passwordField.getPassword()));
                    MessageDialog.showSuccess(dialog, "Student registered successfully!\nAssigned ID: " + saved.getStudentCode());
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
        dialog.add(new JScrollPane(form), BorderLayout.CENTER);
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
