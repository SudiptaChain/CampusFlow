package com.campusflow.view;

import com.campusflow.config.AppConfig;
import com.campusflow.config.DatabaseConfig;
import com.campusflow.config.SampleDataSeeder;
import com.campusflow.controller.ApplicationContext;
import com.campusflow.exception.CampusFlowException;
import com.campusflow.model.User;
import com.campusflow.util.ThemeUtil;
import com.campusflow.view.components.MessageDialog;
import com.campusflow.view.dialogs.DatabaseSettingsDialog;

import javax.swing.*;
import java.awt.*;

/**
 * Modern split-pane login screen with database connection indicator and role-based redirect.
 */
public class LoginFrame extends JFrame {
    private final ApplicationContext ctx;
    private final JTextField usernameField;
    private final JPasswordField passwordField;
    private final JLabel dbStatusLabel;
    private final JButton loginButton;

    public LoginFrame(ApplicationContext ctx) {
        this.ctx = ctx;
        setTitle("CampusFlow - Smart Campus Management System");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(920, 560);
        setMinimumSize(new Dimension(820, 500));
        setLocationRelativeTo(null);

        JPanel root = new JPanel(new GridLayout(1, 2));

        // Left Branded Hero Panel
        JPanel left = new JPanel();
        left.setBackground(ThemeUtil.PRIMARY_DARK);
        left.setLayout(new BoxLayout(left, BoxLayout.Y_AXIS));
        left.setBorder(BorderFactory.createEmptyBorder(48, 42, 48, 42));

        JLabel brandBadge = new JLabel("CAMPUSFLOW ERP");
        brandBadge.setFont(ThemeUtil.FONT_SMALL);
        brandBadge.setForeground(ThemeUtil.ACCENT);

        JLabel title = new JLabel("Smart Campus");
        title.setFont(new Font("Segoe UI", Font.BOLD, 34));
        title.setForeground(Color.WHITE);

        JLabel title2 = new JLabel("Management System");
        title2.setFont(new Font("Segoe UI", Font.BOLD, 28));
        title2.setForeground(new Color(191, 219, 254));

        JTextArea desc = new JTextArea(
                "Centralized academic administration platform for students, faculty, " +
                "courses, daily attendance, semester fees, examinations, and campus announcements."
        );
        desc.setFont(ThemeUtil.FONT_BODY);
        desc.setForeground(new Color(203, 213, 225));
        desc.setBackground(ThemeUtil.PRIMARY_DARK);
        desc.setLineWrap(true);
        desc.setWrapStyleWord(true);
        desc.setEditable(false);
        desc.setMaximumSize(new Dimension(380, 90));
        desc.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel instLabel = new JLabel(AppConfig.getInstitutionName());
        instLabel.setFont(ThemeUtil.FONT_BODY_BOLD);
        instLabel.setForeground(Color.WHITE);

        left.add(brandBadge);
        left.add(Box.createVerticalStrut(12));
        left.add(title);
        left.add(title2);
        left.add(Box.createVerticalStrut(20));
        left.add(desc);
        left.add(Box.createVerticalGlue());
        left.add(instLabel);

        // Right Login Form Panel
        JPanel right = new JPanel(new GridBagLayout());
        right.setBackground(Color.WHITE);
        right.setBorder(BorderFactory.createEmptyBorder(36, 44, 36, 44));

        JPanel formBox = new JPanel();
        formBox.setLayout(new BoxLayout(formBox, BoxLayout.Y_AXIS));
        formBox.setBackground(Color.WHITE);
        formBox.setPreferredSize(new Dimension(350, 420));

        JLabel signInTitle = new JLabel("Sign In to Your Account");
        signInTitle.setFont(ThemeUtil.FONT_TITLE);
        signInTitle.setForeground(ThemeUtil.TEXT_PRIMARY);
        signInTitle.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel subTitle = new JLabel("Enter your CampusFlow credentials to continue");
        subTitle.setFont(ThemeUtil.FONT_SMALL);
        subTitle.setForeground(ThemeUtil.TEXT_SECONDARY);
        subTitle.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel userLabel = new JLabel("Username");
        userLabel.setFont(ThemeUtil.FONT_BODY_BOLD);
        userLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

        usernameField = new JTextField();
        usernameField.setFont(ThemeUtil.FONT_BODY);
        usernameField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        usernameField.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel passLabel = new JLabel("Password");
        passLabel.setFont(ThemeUtil.FONT_BODY_BOLD);
        passLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

        passwordField = new JPasswordField();
        passwordField.setFont(ThemeUtil.FONT_BODY);
        passwordField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        passwordField.setAlignmentX(Component.LEFT_ALIGNMENT);

        JCheckBox showPassCheck = new JCheckBox("Show password");
        showPassCheck.setBackground(Color.WHITE);
        showPassCheck.setFont(ThemeUtil.FONT_SMALL);
        showPassCheck.setAlignmentX(Component.LEFT_ALIGNMENT);
        char defaultEcho = passwordField.getEchoChar();
        showPassCheck.addActionListener(e ->
                passwordField.setEchoChar(showPassCheck.isSelected() ? (char) 0 : defaultEcho));

        loginButton = ThemeUtil.primaryButton("Sign In");
        loginButton.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        loginButton.setAlignmentX(Component.LEFT_ALIGNMENT);

        // Demo quick-fill buttons
        JPanel demoPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        demoPanel.setBackground(Color.WHITE);
        demoPanel.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel demoLbl = new JLabel("Demo:");
        demoLbl.setFont(ThemeUtil.FONT_SMALL);
        demoLbl.setForeground(ThemeUtil.TEXT_SECONDARY);
        JButton adminFill = ThemeUtil.secondaryButton("Admin");
        JButton facultyFill = ThemeUtil.secondaryButton("Faculty");
        JButton studentFill = ThemeUtil.secondaryButton("Student");
        adminFill.addActionListener(e -> fillCredentials("admin", "Admin@123"));
        facultyFill.addActionListener(e -> fillCredentials("faculty1", "Faculty@123"));
        studentFill.addActionListener(e -> fillCredentials("student1", "Student@123"));
        demoPanel.add(demoLbl);
        demoPanel.add(adminFill);
        demoPanel.add(facultyFill);
        demoPanel.add(studentFill);

        // DB Connection Footer
        JPanel dbFooter = new JPanel(new BorderLayout(8, 0));
        dbFooter.setBackground(new Color(248, 250, 252));
        dbFooter.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(ThemeUtil.BORDER_COLOR, 1, true),
                BorderFactory.createEmptyBorder(8, 10, 8, 10)
        ));
        dbFooter.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
        dbFooter.setAlignmentX(Component.LEFT_ALIGNMENT);

        dbStatusLabel = new JLabel("Checking MySQL...");
        dbStatusLabel.setFont(ThemeUtil.FONT_SMALL);
        JButton dbConfigBtn = ThemeUtil.secondaryButton("DB Settings");
        dbConfigBtn.addActionListener(e -> {
            new DatabaseSettingsDialog(this).setVisible(true);
            refreshDatabaseStatus();
        });
        dbFooter.add(dbStatusLabel, BorderLayout.CENTER);
        dbFooter.add(dbConfigBtn, BorderLayout.EAST);

        formBox.add(signInTitle);
        formBox.add(Box.createVerticalStrut(4));
        formBox.add(subTitle);
        formBox.add(Box.createVerticalStrut(24));
        formBox.add(userLabel);
        formBox.add(Box.createVerticalStrut(6));
        formBox.add(usernameField);
        formBox.add(Box.createVerticalStrut(14));
        formBox.add(passLabel);
        formBox.add(Box.createVerticalStrut(6));
        formBox.add(passwordField);
        formBox.add(Box.createVerticalStrut(8));
        formBox.add(showPassCheck);
        formBox.add(Box.createVerticalStrut(16));
        formBox.add(loginButton);
        formBox.add(Box.createVerticalStrut(14));
        formBox.add(demoPanel);
        formBox.add(Box.createVerticalStrut(16));
        formBox.add(dbFooter);

        right.add(formBox);

        root.add(left);
        root.add(right);
        setContentPane(root);

        loginButton.addActionListener(e -> attemptLogin());
        getRootPane().setDefaultButton(loginButton);

        refreshDatabaseStatus();
    }

    private void fillCredentials(String user, String pass) {
        usernameField.setText(user);
        passwordField.setText(pass);
    }

    private void refreshDatabaseStatus() {
        SwingWorker<Boolean, Void> worker = new SwingWorker<>() {
            @Override
            protected Boolean doInBackground() {
                boolean ok = DatabaseConfig.testConnection();
                if (ok) {
                    SampleDataSeeder.seedIfEmpty(ctx);
                }
                return ok;
            }

            @Override
            protected void done() {
                try {
                    if (get()) {
                        dbStatusLabel.setText("MySQL: Connected (campusflow_db)");
                        dbStatusLabel.setForeground(ThemeUtil.SUCCESS);
                    } else {
                        dbStatusLabel.setText("MySQL: Disconnected (check DB Settings)");
                        dbStatusLabel.setForeground(ThemeUtil.DANGER);
                    }
                } catch (Exception ex) {
                    dbStatusLabel.setText("MySQL: Connection error");
                    dbStatusLabel.setForeground(ThemeUtil.DANGER);
                }
            }
        };
        worker.execute();
    }

    private void attemptLogin() {
        String username = usernameField.getText().trim();
        String password = new String(passwordField.getPassword());
        loginButton.setEnabled(false);

        try {
            User user = ctx.getAuthController().login(username, password);
            MainDashboardFrame dashboard = new MainDashboardFrame(ctx, user);
            dashboard.setVisible(true);
            dispose();
        } catch (CampusFlowException ex) {
            MessageDialog.showError(this, ex.getMessage());
            loginButton.setEnabled(true);
        }
    }
}
