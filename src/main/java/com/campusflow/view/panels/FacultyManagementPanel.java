package com.campusflow.view.panels;

import com.campusflow.controller.ApplicationContext;
import com.campusflow.exception.CampusFlowException;
import com.campusflow.model.Department;
import com.campusflow.model.Faculty;
import com.campusflow.model.enums.FacultyStatus;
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
 * Manages faculty registration, search, profile inspection, editing, and deletion.
 */
public class FacultyManagementPanel extends JPanel implements RefreshablePanel {
    private final ApplicationContext ctx;
    private final JTextField searchField;
    private final DefaultTableModel tableModel;
    private final JTable table;
    private List<Faculty> currentList = new ArrayList<>();
    private List<Department> departments = new ArrayList<>();

    public FacultyManagementPanel(ApplicationContext ctx) {
        this.ctx = ctx;
        setLayout(new BorderLayout(14, 14));
        setBackground(ThemeUtil.BG_CANVAS);
        setBorder(BorderFactory.createEmptyBorder(18, 22, 18, 22));

        JPanel topCard = new JPanel(new BorderLayout(12, 10));
        topCard.setBackground(ThemeUtil.BG_CARD);
        topCard.setBorder(ThemeUtil.cardBorder());

        JPanel searchBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        searchBar.setOpaque(false);
        searchField = new JTextField(24);
        searchField.setFont(ThemeUtil.FONT_BODY);
        JButton searchBtn = ThemeUtil.secondaryButton("Search");
        JButton resetBtn = ThemeUtil.secondaryButton("Reset");
        searchBar.add(new JLabel("Search (ID/Name/Dept):"));
        searchBar.add(searchField);
        searchBar.add(searchBtn);
        searchBar.add(resetBtn);

        JPanel actionsBar = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actionsBar.setOpaque(false);
        JButton viewBtn = ThemeUtil.secondaryButton("View Profile");
        actionsBar.add(viewBtn);
        if (SessionManager.hasRole(UserRole.ADMIN)) {
            JButton addBtn = ThemeUtil.primaryButton("+ Register Faculty");
            JButton editBtn = ThemeUtil.secondaryButton("Edit");
            JButton deleteBtn = ThemeUtil.dangerButton("Delete");
            addBtn.addActionListener(e -> openFacultyDialog(null));
            editBtn.addActionListener(e -> {
                Faculty f = getSelected();
                if (f != null) openFacultyDialog(f);
            });
            deleteBtn.addActionListener(e -> deleteSelected());
            actionsBar.add(addBtn);
            actionsBar.add(editBtn);
            actionsBar.add(deleteBtn);
        }

        topCard.add(searchBar, BorderLayout.WEST);
        topCard.add(actionsBar, BorderLayout.EAST);
        add(topCard, BorderLayout.NORTH);

        JPanel tableCard = new JPanel(new BorderLayout());
        tableCard.setBackground(ThemeUtil.BG_CARD);
        tableCard.setBorder(ThemeUtil.cardBorder());

        tableModel = new DefaultTableModel(
                new Object[]{"Faculty ID", "Full Name", "Department", "Designation", "Qualification", "Email", "Status"}, 0) {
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
        viewBtn.addActionListener(e -> {
            Faculty f = getSelected();
            if (f != null) showProfileDialog(f);
        });
    }

    @Override
    public void refreshData() {
        try {
            departments = ctx.getDepartmentController().getAllDepartments();
            currentList = ctx.getFacultyController().getAllFaculty();
            populateTable(currentList);
        } catch (CampusFlowException ex) {
            MessageDialog.showError(this, ex.getMessage());
        }
    }

    private void search() {
        try {
            currentList = ctx.getFacultyController().searchFaculty(searchField.getText().trim());
            populateTable(currentList);
        } catch (CampusFlowException ex) {
            MessageDialog.showError(this, ex.getMessage());
        }
    }

    private void populateTable(List<Faculty> list) {
        tableModel.setRowCount(0);
        for (Faculty f : list) {
            tableModel.addRow(new Object[]{
                    f.getFacultyCode(),
                    f.getFullName(),
                    f.getDepartmentCode() != null ? f.getDepartmentCode() : f.getDepartmentName(),
                    f.getDesignation(),
                    f.getQualification(),
                    f.getEmail(),
                    f.getStatus()
            });
        }
    }

    private Faculty getSelected() {
        int row = table.getSelectedRow();
        if (row < 0 || row >= currentList.size()) {
            MessageDialog.showWarning(this, "Please select a faculty member.");
            return null;
        }
        return currentList.get(row);
    }

    private void deleteSelected() {
        Faculty f = getSelected();
        if (f == null) return;
        if (MessageDialog.confirmDelete(this, "faculty member " + f.getDisplayTitle())) {
            try {
                ctx.getFacultyController().deleteFaculty(f.getFacultyId());
                MessageDialog.showSuccess(this, "Faculty record deleted.");
                refreshData();
            } catch (CampusFlowException ex) {
                MessageDialog.showError(this, ex.getMessage());
            }
        }
    }

    private void showProfileDialog(Faculty f) {
        JDialog dialog = new JDialog(SwingUtilities.getWindowAncestor(this), "Faculty Profile", Dialog.ModalityType.APPLICATION_MODAL);
        dialog.setSize(450, 380);
        dialog.setLocationRelativeTo(this);
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBackground(Color.WHITE);
        panel.setBorder(BorderFactory.createEmptyBorder(18, 22, 18, 22));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(6, 6, 6, 6);
        gbc.anchor = GridBagConstraints.WEST;
        gbc.fill = GridBagConstraints.HORIZONTAL;

        addRow(panel, gbc, 0, "Faculty ID:", f.getFacultyCode());
        addRow(panel, gbc, 1, "Full Name:", f.getFullName());
        addRow(panel, gbc, 2, "Username:", f.getUsername());
        addRow(panel, gbc, 3, "Department:", f.getDepartmentName());
        addRow(panel, gbc, 4, "Designation:", f.getDesignation());
        addRow(panel, gbc, 5, "Qualification:", f.getQualification());
        addRow(panel, gbc, 6, "Specialization:", f.getSpecialization() != null ? f.getSpecialization() : "-");
        addRow(panel, gbc, 7, "Email:", f.getEmail());
        addRow(panel, gbc, 8, "Phone:", f.getPhone());
        addRow(panel, gbc, 9, "Joining Date:", DateUtil.formatDisplayDate(f.getJoiningDate()));
        addRow(panel, gbc, 10, "Status:", String.valueOf(f.getStatus()));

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

    private void addRow(JPanel panel, GridBagConstraints gbc, int row, String label, String val) {
        gbc.gridx = 0; gbc.gridy = row; gbc.weightx = 0.35;
        JLabel l = new JLabel(label);
        l.setFont(ThemeUtil.FONT_BODY_BOLD);
        l.setForeground(ThemeUtil.TEXT_SECONDARY);
        panel.add(l, gbc);

        gbc.gridx = 1; gbc.weightx = 0.65;
        JLabel v = new JLabel(val);
        v.setFont(ThemeUtil.FONT_BODY);
        panel.add(v, gbc);
    }

    private void openFacultyDialog(Faculty existing) {
        boolean isEdit = existing != null;
        JDialog dialog = new JDialog(SwingUtilities.getWindowAncestor(this),
                isEdit ? "Edit Faculty" : "Register Faculty Member", Dialog.ModalityType.APPLICATION_MODAL);
        dialog.setSize(500, isEdit ? 470 : 540);
        dialog.setLocationRelativeTo(this);

        JPanel form = new JPanel(new GridBagLayout());
        form.setBackground(Color.WHITE);
        form.setBorder(BorderFactory.createEmptyBorder(16, 20, 16, 20));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(5, 6, 5, 6);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        JTextField codeField = new JTextField(isEdit ? existing.getFacultyCode() : "", 20);
        codeField.setEditable(!isEdit);
        JTextField nameField = new JTextField(isEdit ? existing.getFullName() : "", 20);
        JTextField emailField = new JTextField(isEdit ? existing.getEmail() : "", 20);
        JTextField phoneField = new JTextField(isEdit ? existing.getPhone() : "", 20);
        JComboBox<Department> deptCombo = new JComboBox<>(departments.toArray(new Department[0]));
        if (isEdit) {
            for (int i = 0; i < departments.size(); i++) {
                if (departments.get(i).getDepartmentId() == existing.getDepartmentId()) {
                    deptCombo.setSelectedIndex(i);
                    break;
                }
            }
        }
        JTextField desigField = new JTextField(isEdit ? existing.getDesignation() : "Assistant Professor", 20);
        JTextField qualField = new JTextField(isEdit ? existing.getQualification() : "M.Tech / Ph.D.", 20);
        JTextField specField = new JTextField(isEdit && existing.getSpecialization() != null ? existing.getSpecialization() : "", 20);
        JTextField joinField = new JTextField(isEdit ? DateUtil.formatDate(existing.getJoiningDate()) : DateUtil.formatDate(LocalDate.now()), 20);
        JComboBox<FacultyStatus> statusCombo = new JComboBox<>(FacultyStatus.values());
        if (isEdit) statusCombo.setSelectedItem(existing.getStatus());

        JTextField userField = new JTextField(20);
        JPasswordField passField = new JPasswordField(20);

        int r = 0;
        addFormRow(form, gbc, r++, isEdit ? "Faculty ID:" : "Faculty ID (optional):", codeField);
        addFormRow(form, gbc, r++, "Full Name *:", nameField);
        addFormRow(form, gbc, r++, "Email *:", emailField);
        addFormRow(form, gbc, r++, "Phone *:", phoneField);
        addFormRow(form, gbc, r++, "Department *:", deptCombo);
        addFormRow(form, gbc, r++, "Designation *:", desigField);
        addFormRow(form, gbc, r++, "Qualification *:", qualField);
        addFormRow(form, gbc, r++, "Specialization:", specField);
        addFormRow(form, gbc, r++, "Joining Date (YYYY-MM-DD):", joinField);
        addFormRow(form, gbc, r++, "Status:", statusCombo);
        if (!isEdit) {
            addFormRow(form, gbc, r++, "Login Username *:", userField);
            addFormRow(form, gbc, r++, "Initial Password *:", passField);
        }

        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 10));
        footer.setBackground(Color.WHITE);
        JButton cancelBtn = ThemeUtil.secondaryButton("Cancel");
        JButton saveBtn = ThemeUtil.primaryButton(isEdit ? "Save Changes" : "Register Faculty");
        cancelBtn.addActionListener(e -> dialog.dispose());
        saveBtn.addActionListener(e -> {
            try {
                Department d = (Department) deptCombo.getSelectedItem();
                if (d == null) {
                    MessageDialog.showError(dialog, "Please create a department first.");
                    return;
                }
                Faculty f = isEdit ? existing : new Faculty();
                if (!isEdit) f.setFacultyCode(codeField.getText().trim());
                f.setFullName(nameField.getText().trim());
                f.setEmail(emailField.getText().trim());
                f.setPhone(phoneField.getText().trim());
                f.setDepartmentId(d.getDepartmentId());
                f.setDesignation(desigField.getText().trim());
                f.setQualification(qualField.getText().trim());
                f.setSpecialization(specField.getText().trim());
                f.setJoiningDate(DateUtil.parseDate(joinField.getText().trim(), "Joining date"));
                f.setStatus((FacultyStatus) statusCombo.getSelectedItem());

                if (isEdit) {
                    ctx.getFacultyController().updateFaculty(f);
                    MessageDialog.showSuccess(dialog, "Faculty updated successfully.");
                } else {
                    Faculty saved = ctx.getFacultyController().registerFaculty(
                            f, userField.getText().trim(), new String(passField.getPassword()));
                    MessageDialog.showSuccess(dialog, "Faculty registered! Assigned ID: " + saved.getFacultyCode());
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
