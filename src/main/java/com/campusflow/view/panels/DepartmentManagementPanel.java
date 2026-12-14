package com.campusflow.view.panels;

import com.campusflow.controller.ApplicationContext;
import com.campusflow.exception.CampusFlowException;
import com.campusflow.model.Department;
import com.campusflow.util.ThemeUtil;
import com.campusflow.view.components.MessageDialog;
import com.campusflow.view.components.RefreshablePanel;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;

/**
 * Administrator panel to create, edit, and remove academic departments.
 */
public class DepartmentManagementPanel extends JPanel implements RefreshablePanel {
    private final ApplicationContext ctx;
    private final DefaultTableModel tableModel;
    private final JTable table;
    private List<Department> currentList = new ArrayList<>();

    public DepartmentManagementPanel(ApplicationContext ctx) {
        this.ctx = ctx;
        setLayout(new BorderLayout(14, 14));
        setBackground(ThemeUtil.BG_CANVAS);
        setBorder(BorderFactory.createEmptyBorder(18, 22, 18, 22));

        JPanel topCard = new JPanel(new BorderLayout());
        topCard.setBackground(ThemeUtil.BG_CARD);
        topCard.setBorder(ThemeUtil.cardBorder());

        JLabel title = new JLabel("Academic Departments");
        title.setFont(ThemeUtil.FONT_SUBTITLE);
        topCard.add(title, BorderLayout.WEST);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        JButton addBtn = ThemeUtil.primaryButton("+ Add Department");
        JButton editBtn = ThemeUtil.secondaryButton("Edit");
        JButton deleteBtn = ThemeUtil.dangerButton("Delete");
        actions.add(addBtn);
        actions.add(editBtn);
        actions.add(deleteBtn);
        topCard.add(actions, BorderLayout.EAST);
        add(topCard, BorderLayout.NORTH);

        JPanel tableCard = new JPanel(new BorderLayout());
        tableCard.setBackground(ThemeUtil.BG_CARD);
        tableCard.setBorder(ThemeUtil.cardBorder());

        tableModel = new DefaultTableModel(new Object[]{"Code", "Department Name", "Head of Department", "Description"}, 0) {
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

        addBtn.addActionListener(e -> openDialog(null));
        editBtn.addActionListener(e -> {
            Department d = getSelected();
            if (d != null) openDialog(d);
        });
        deleteBtn.addActionListener(e -> {
            Department d = getSelected();
            if (d != null && MessageDialog.confirmDelete(this, "department " + d.getDisplayTitle())) {
                try {
                    ctx.getDepartmentController().deleteDepartment(d.getDepartmentId());
                    MessageDialog.showSuccess(this, "Department deleted.");
                    refreshData();
                } catch (CampusFlowException ex) {
                    MessageDialog.showError(this, ex.getMessage());
                }
            }
        });
    }

    @Override
    public void refreshData() {
        try {
            currentList = ctx.getDepartmentController().getAllDepartments();
            tableModel.setRowCount(0);
            for (Department d : currentList) {
                tableModel.addRow(new Object[]{
                        d.getDepartmentCode(),
                        d.getDepartmentName(),
                        d.getHeadOfDepartment() != null ? d.getHeadOfDepartment() : "-",
                        d.getDescription() != null ? d.getDescription() : "-"
                });
            }
        } catch (CampusFlowException ex) {
            MessageDialog.showError(this, ex.getMessage());
        }
    }

    private Department getSelected() {
        int row = table.getSelectedRow();
        if (row < 0 || row >= currentList.size()) {
            MessageDialog.showWarning(this, "Please select a department.");
            return null;
        }
        return currentList.get(row);
    }

    private void openDialog(Department existing) {
        boolean isEdit = existing != null;
        JDialog dialog = new JDialog(SwingUtilities.getWindowAncestor(this),
                isEdit ? "Edit Department" : "Add Department", Dialog.ModalityType.APPLICATION_MODAL);
        dialog.setSize(460, 340);
        dialog.setLocationRelativeTo(this);

        JPanel form = new JPanel(new GridBagLayout());
        form.setBackground(Color.WHITE);
        form.setBorder(BorderFactory.createEmptyBorder(16, 20, 16, 20));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(6, 6, 6, 6);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        JTextField codeField = new JTextField(isEdit ? existing.getDepartmentCode() : "", 18);
        JTextField nameField = new JTextField(isEdit ? existing.getDepartmentName() : "", 18);
        JTextField hodField = new JTextField(isEdit && existing.getHeadOfDepartment() != null ? existing.getHeadOfDepartment() : "", 18);
        JTextArea descArea = new JTextArea(isEdit && existing.getDescription() != null ? existing.getDescription() : "", 3, 18);
        descArea.setLineWrap(true);
        descArea.setWrapStyleWord(true);

        addRow(form, gbc, 0, "Department Code *:", codeField);
        addRow(form, gbc, 1, "Department Name *:", nameField);
        addRow(form, gbc, 2, "Head of Department:", hodField);
        addRow(form, gbc, 3, "Description:", new JScrollPane(descArea));

        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 10));
        footer.setBackground(Color.WHITE);
        JButton cancelBtn = ThemeUtil.secondaryButton("Cancel");
        JButton saveBtn = ThemeUtil.primaryButton(isEdit ? "Update" : "Create");
        cancelBtn.addActionListener(e -> dialog.dispose());
        saveBtn.addActionListener(e -> {
            try {
                Department d = isEdit ? existing : new Department();
                d.setDepartmentCode(codeField.getText().trim());
                d.setDepartmentName(nameField.getText().trim());
                d.setHeadOfDepartment(hodField.getText().trim());
                d.setDescription(descArea.getText().trim());
                if (isEdit) {
                    ctx.getDepartmentController().updateDepartment(d);
                    MessageDialog.showSuccess(dialog, "Department updated.");
                } else {
                    ctx.getDepartmentController().createDepartment(d);
                    MessageDialog.showSuccess(dialog, "Department created.");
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

    private void addRow(JPanel panel, GridBagConstraints gbc, int row, String label, JComponent comp) {
        gbc.gridx = 0; gbc.gridy = row; gbc.weightx = 0.35;
        JLabel l = new JLabel(label);
        l.setFont(ThemeUtil.FONT_BODY_BOLD);
        panel.add(l, gbc);
        gbc.gridx = 1; gbc.weightx = 0.65;
        panel.add(comp, gbc);
    }
}
