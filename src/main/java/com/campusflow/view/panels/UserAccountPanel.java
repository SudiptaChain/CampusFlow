package com.campusflow.view.panels;

import com.campusflow.controller.ApplicationContext;
import com.campusflow.exception.CampusFlowException;
import com.campusflow.model.User;
import com.campusflow.util.DateUtil;
import com.campusflow.util.ThemeUtil;
import com.campusflow.view.components.MessageDialog;
import com.campusflow.view.components.RefreshablePanel;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;

/**
 * Administrator panel to manage user accounts, activation state, and password resets.
 */
public class UserAccountPanel extends JPanel implements RefreshablePanel {
    private final ApplicationContext ctx;
    private final DefaultTableModel tableModel;
    private final JTable table;
    private List<User> users = new ArrayList<>();

    public UserAccountPanel(ApplicationContext ctx) {
        this.ctx = ctx;
        setLayout(new BorderLayout(14, 14));
        setBackground(ThemeUtil.BG_CANVAS);
        setBorder(BorderFactory.createEmptyBorder(18, 22, 18, 22));

        JPanel topCard = new JPanel(new BorderLayout());
        topCard.setBackground(ThemeUtil.BG_CARD);
        topCard.setBorder(ThemeUtil.cardBorder());
        JLabel title = new JLabel("System User Accounts & Access Control");
        title.setFont(ThemeUtil.FONT_SUBTITLE);
        topCard.add(title, BorderLayout.WEST);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        JButton addAdminBtn = ThemeUtil.primaryButton("+ Create Admin Account");
        JButton toggleBtn = ThemeUtil.secondaryButton("Activate / Deactivate");
        JButton resetPwBtn = ThemeUtil.secondaryButton("Reset Password");
        actions.add(addAdminBtn);
        actions.add(toggleBtn);
        actions.add(resetPwBtn);
        topCard.add(actions, BorderLayout.EAST);
        add(topCard, BorderLayout.NORTH);

        JPanel tableCard = new JPanel(new BorderLayout());
        tableCard.setBackground(ThemeUtil.BG_CARD);
        tableCard.setBorder(ThemeUtil.cardBorder());
        tableModel = new DefaultTableModel(
                new Object[]{"User ID", "Username", "Full Name", "Email", "Role", "Status", "Last Login"}, 0) {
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

        addAdminBtn.addActionListener(e -> openCreateAdminDialog());
        toggleBtn.addActionListener(e -> toggleSelectedUser());
        resetPwBtn.addActionListener(e -> resetSelectedPassword());
    }

    @Override
    public void refreshData() {
        try {
            users = ctx.getAuthController().listUsers();
            tableModel.setRowCount(0);
            for (User u : users) {
                tableModel.addRow(new Object[]{
                        u.getUserId(),
                        u.getUsername(),
                        u.getFullName(),
                        u.getEmail(),
                        u.getRole(),
                        u.isActive() ? "ACTIVE" : "INACTIVE",
                        DateUtil.formatDisplayDateTime(u.getLastLogin())
                });
            }
        } catch (CampusFlowException ex) {
            MessageDialog.showError(this, ex.getMessage());
        }
    }

    private User getSelected() {
        int row = table.getSelectedRow();
        if (row < 0 || row >= users.size()) {
            MessageDialog.showWarning(this, "Please select a user account.");
            return null;
        }
        return users.get(row);
    }

    private void toggleSelectedUser() {
        User u = getSelected();
        if (u == null) return;
        boolean nextState = !u.isActive();
        if (MessageDialog.confirm(this, "Confirm Status Change",
                (nextState ? "Activate" : "Deactivate") + " account '" + u.getUsername() + "'?")) {
            try {
                ctx.getAuthController().setUserActive(u.getUserId(), nextState);
                MessageDialog.showSuccess(this, "Account status updated.");
                refreshData();
            } catch (CampusFlowException ex) {
                MessageDialog.showError(this, ex.getMessage());
            }
        }
    }

    private void resetSelectedPassword() {
        User u = getSelected();
        if (u == null) return;
        JPasswordField pf = new JPasswordField(18);
        int ok = JOptionPane.showConfirmDialog(this, pf,
                "Enter new password for " + u.getUsername() + ":", JOptionPane.OK_CANCEL_OPTION);
        if (ok == JOptionPane.OK_OPTION) {
            try {
                ctx.getAuthController().resetUserPassword(u.getUserId(), new String(pf.getPassword()));
                MessageDialog.showSuccess(this, "Password reset successfully.");
            } catch (CampusFlowException ex) {
                MessageDialog.showError(this, ex.getMessage());
            }
        }
    }

    private void openCreateAdminDialog() {
        JDialog dialog = new JDialog(SwingUtilities.getWindowAncestor(this),
                "Create Administrator Account", Dialog.ModalityType.APPLICATION_MODAL);
        dialog.setSize(430, 300);
        dialog.setLocationRelativeTo(this);

        JPanel form = new JPanel(new GridBagLayout());
        form.setBackground(Color.WHITE);
        form.setBorder(BorderFactory.createEmptyBorder(16, 20, 16, 20));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(6, 6, 6, 6);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        JTextField userField = new JTextField(18);
        JTextField nameField = new JTextField(18);
        JTextField emailField = new JTextField(18);
        JPasswordField passField = new JPasswordField(18);

        addRow(form, gbc, 0, "Username *:", userField);
        addRow(form, gbc, 1, "Full Name *:", nameField);
        addRow(form, gbc, 2, "Email *:", emailField);
        addRow(form, gbc, 3, "Password *:", passField);

        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 10));
        footer.setBackground(Color.WHITE);
        JButton cancelBtn = ThemeUtil.secondaryButton("Cancel");
        JButton saveBtn = ThemeUtil.primaryButton("Create Admin");
        cancelBtn.addActionListener(e -> dialog.dispose());
        saveBtn.addActionListener(e -> {
            try {
                ctx.getAuthController().createAdminUser(
                        userField.getText().trim(),
                        new String(passField.getPassword()),
                        nameField.getText().trim(),
                        emailField.getText().trim());
                MessageDialog.showSuccess(dialog, "Administrator account created.");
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
