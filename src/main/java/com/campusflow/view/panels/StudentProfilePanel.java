package com.campusflow.view.panels;

import com.campusflow.controller.ApplicationContext;
import com.campusflow.model.Student;
import com.campusflow.model.User;
import com.campusflow.util.DateUtil;
import com.campusflow.util.SessionManager;
import com.campusflow.util.ThemeUtil;
import com.campusflow.view.components.RefreshablePanel;
import com.campusflow.view.dialogs.ChangePasswordDialog;

import javax.swing.*;
import java.awt.*;

/**
 * Displays the logged-in student's personal and academic profile.
 */
public class StudentProfilePanel extends JPanel implements RefreshablePanel {
    private final ApplicationContext ctx;
    private final JPanel detailsGrid;

    public StudentProfilePanel(ApplicationContext ctx) {
        this.ctx = ctx;
        setLayout(new BorderLayout(16, 16));
        setBackground(ThemeUtil.BG_CANVAS);
        setBorder(BorderFactory.createEmptyBorder(20, 24, 20, 24));

        JPanel card = new JPanel(new BorderLayout(12, 12));
        card.setBackground(ThemeUtil.BG_CARD);
        card.setBorder(ThemeUtil.cardBorder());

        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        JLabel title = new JLabel("My Student Profile");
        title.setFont(ThemeUtil.FONT_TITLE);
        JButton changePwBtn = ThemeUtil.primaryButton("Change Password");
        changePwBtn.addActionListener(e ->
                new ChangePasswordDialog(SwingUtilities.getWindowAncestor(this), ctx.getAuthController()).setVisible(true));
        header.add(title, BorderLayout.WEST);
        header.add(changePwBtn, BorderLayout.EAST);
        card.add(header, BorderLayout.NORTH);

        detailsGrid = new JPanel(new GridBagLayout());
        detailsGrid.setOpaque(false);
        card.add(detailsGrid, BorderLayout.CENTER);
        add(card, BorderLayout.NORTH);
    }

    @Override
    public void refreshData() {
        detailsGrid.removeAll();
        Student s = SessionManager.getCurrentStudent();
        User u = SessionManager.getCurrentUser();
        if (s == null || u == null) {
            return;
        }
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(8, 10, 8, 10);
        gbc.anchor = GridBagConstraints.WEST;
        gbc.fill = GridBagConstraints.HORIZONTAL;

        int r = 0;
        addRow(gbc, r++, "Student ID:", s.getStudentCode());
        addRow(gbc, r++, "Full Name:", s.getFullName());
        addRow(gbc, r++, "Username:", u.getUsername());
        addRow(gbc, r++, "Department:", s.getDepartmentName() + " (" + s.getDepartmentCode() + ")");
        addRow(gbc, r++, "Current Semester:", "Semester " + s.getCurrentSemester());
        addRow(gbc, r++, "Admission Year:", String.valueOf(s.getAdmissionYear()));
        addRow(gbc, r++, "Email:", s.getEmail());
        addRow(gbc, r++, "Phone:", s.getPhone());
        addRow(gbc, r++, "Date of Birth:", DateUtil.formatDisplayDate(s.getDateOfBirth()));
        addRow(gbc, r++, "Gender:", String.valueOf(s.getGender()));
        addRow(gbc, r++, "Address:", s.getAddress() != null ? s.getAddress() : "-");
        addRow(gbc, r++, "Academic Status:", String.valueOf(s.getStatus()));

        detailsGrid.revalidate();
        detailsGrid.repaint();
    }

    private void addRow(GridBagConstraints gbc, int row, String label, String val) {
        gbc.gridx = 0; gbc.gridy = row; gbc.weightx = 0.25;
        JLabel l = new JLabel(label);
        l.setFont(ThemeUtil.FONT_BODY_BOLD);
        l.setForeground(ThemeUtil.TEXT_SECONDARY);
        detailsGrid.add(l, gbc);

        gbc.gridx = 1; gbc.weightx = 0.75;
        JLabel v = new JLabel(val);
        v.setFont(ThemeUtil.FONT_BODY);
        v.setForeground(ThemeUtil.TEXT_PRIMARY);
        detailsGrid.add(v, gbc);
    }
}
