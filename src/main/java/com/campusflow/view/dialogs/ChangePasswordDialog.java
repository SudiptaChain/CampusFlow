package com.campusflow.view.dialogs;

import com.campusflow.controller.AuthController;
import com.campusflow.exception.CampusFlowException;
import com.campusflow.util.ThemeUtil;
import com.campusflow.view.components.MessageDialog;

import javax.swing.*;
import java.awt.*;

/**
 * Dialog allowing the currently logged-in user to securely update their password.
 */
public class ChangePasswordDialog extends JDialog {
    public ChangePasswordDialog(Window owner, AuthController authController) {
        super(owner, "Change Password", ModalityType.APPLICATION_MODAL);
        setSize(420, 270);
        setLocationRelativeTo(owner);
        setResizable(false);

        JPanel root = new JPanel(new BorderLayout(12, 12));
        root.setBorder(BorderFactory.createEmptyBorder(18, 20, 18, 20));
        root.setBackground(Color.WHITE);

        JLabel title = new JLabel("Update Account Password");
        title.setFont(ThemeUtil.FONT_SUBTITLE);
        root.add(title, BorderLayout.NORTH);

        JPanel form = new JPanel(new GridBagLayout());
        form.setOpaque(false);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(6, 6, 6, 6);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        JPasswordField currentField = new JPasswordField(20);
        JPasswordField newField = new JPasswordField(20);
        JPasswordField confirmField = new JPasswordField(20);

        addRow(form, gbc, 0, "Current Password:", currentField);
        addRow(form, gbc, 1, "New Password:", newField);
        addRow(form, gbc, 2, "Confirm Password:", confirmField);
        root.add(form, BorderLayout.CENTER);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        JButton cancelBtn = ThemeUtil.secondaryButton("Cancel");
        JButton saveBtn = ThemeUtil.primaryButton("Update Password");

        cancelBtn.addActionListener(e -> dispose());
        saveBtn.addActionListener(e -> {
            String curr = new String(currentField.getPassword());
            String next = new String(newField.getPassword());
            String conf = new String(confirmField.getPassword());
            if (!next.equals(conf)) {
                MessageDialog.showError(this, "New password and confirmation do not match.");
                return;
            }
            try {
                authController.changeOwnPassword(curr, next);
                MessageDialog.showSuccess(this, "Password updated successfully.");
                dispose();
            } catch (CampusFlowException ex) {
                MessageDialog.showError(this, ex.getMessage());
            }
        });

        actions.add(cancelBtn);
        actions.add(saveBtn);
        root.add(actions, BorderLayout.SOUTH);
        setContentPane(root);
    }

    private void addRow(JPanel panel, GridBagConstraints gbc, int row, String label, JComponent field) {
        gbc.gridx = 0;
        gbc.gridy = row;
        gbc.weightx = 0;
        JLabel lbl = new JLabel(label);
        lbl.setFont(ThemeUtil.FONT_BODY_BOLD);
        panel.add(lbl, gbc);

        gbc.gridx = 1;
        gbc.weightx = 1;
        field.setFont(ThemeUtil.FONT_BODY);
        panel.add(field, gbc);
    }
}
