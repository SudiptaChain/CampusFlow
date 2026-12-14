package com.campusflow.view.dialogs;

import com.campusflow.config.DatabaseConfig;
import com.campusflow.util.ThemeUtil;
import com.campusflow.view.components.MessageDialog;

import javax.swing.*;
import java.awt.*;

/**
 * Allows configuring and testing the MySQL JDBC connection at runtime.
 */
public class DatabaseSettingsDialog extends JDialog {
    private final JTextField urlField;
    private final JTextField userField;
    private final JPasswordField passField;

    public DatabaseSettingsDialog(Window owner) {
        super(owner, "Database Connection Settings", ModalityType.APPLICATION_MODAL);
        setSize(520, 290);
        setLocationRelativeTo(owner);
        setResizable(false);

        JPanel root = new JPanel(new BorderLayout(12, 12));
        root.setBorder(BorderFactory.createEmptyBorder(18, 20, 18, 20));
        root.setBackground(Color.WHITE);

        JLabel header = new JLabel("MySQL Connection Configuration");
        header.setFont(ThemeUtil.FONT_SUBTITLE);
        header.setForeground(ThemeUtil.TEXT_PRIMARY);
        root.add(header, BorderLayout.NORTH);

        JPanel form = new JPanel(new GridBagLayout());
        form.setOpaque(false);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(6, 6, 6, 6);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        urlField = new JTextField(DatabaseConfig.getUrl(), 30);
        userField = new JTextField(DatabaseConfig.getUsername(), 30);
        passField = new JPasswordField("", 30);

        addRow(form, gbc, 0, "JDBC URL:", urlField);
        addRow(form, gbc, 1, "MySQL Username:", userField);
        addRow(form, gbc, 2, "MySQL Password:", passField);
        root.add(form, BorderLayout.CENTER);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        buttons.setOpaque(false);
        JButton testBtn = ThemeUtil.secondaryButton("Test Connection");
        JButton saveBtn = ThemeUtil.primaryButton("Save & Apply");
        JButton cancelBtn = ThemeUtil.secondaryButton("Cancel");

        testBtn.addActionListener(e -> {
            DatabaseConfig.configure(urlField.getText().trim(), userField.getText().trim(), new String(passField.getPassword()));
            String result = DatabaseConfig.testConnectionMessage();
            if ("Connected".equals(result)) {
                MessageDialog.showSuccess(this, "Successfully connected to MySQL database!");
            } else {
                MessageDialog.showError(this, "Connection failed: " + result);
            }
        });

        saveBtn.addActionListener(e -> {
            DatabaseConfig.configure(urlField.getText().trim(), userField.getText().trim(), new String(passField.getPassword()));
            dispose();
        });

        cancelBtn.addActionListener(e -> dispose());

        buttons.add(testBtn);
        buttons.add(cancelBtn);
        buttons.add(saveBtn);
        root.add(buttons, BorderLayout.SOUTH);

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
