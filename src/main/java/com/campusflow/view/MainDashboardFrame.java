package com.campusflow.view;

import com.campusflow.config.AppConfig;
import com.campusflow.controller.ApplicationContext;
import com.campusflow.model.User;
import com.campusflow.model.enums.UserRole;
import com.campusflow.util.ThemeUtil;
import com.campusflow.view.components.MessageDialog;
import com.campusflow.view.components.RefreshablePanel;
import com.campusflow.view.components.SidebarButton;
import com.campusflow.view.dialogs.ChangePasswordDialog;
import com.campusflow.view.panels.*;

import javax.swing.*;
import java.awt.*;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Role-aware primary application window with sidebar navigation and dynamic module cards.
 */
public class MainDashboardFrame extends JFrame {
    private final ApplicationContext ctx;
    private final User currentUser;

    private final JPanel sidebarMenuPanel;
    private final JPanel contentArea;
    private final CardLayout cardLayout;
    private final JLabel pageTitleLabel;

    private final Map<String, SidebarButton> navButtons = new LinkedHashMap<>();
    private final Map<String, JPanel> panels = new LinkedHashMap<>();
    private String activeCardKey;

    public MainDashboardFrame(ApplicationContext ctx, User currentUser) {
        this.ctx = ctx;
        this.currentUser = currentUser;

        setTitle("CampusFlow - " + currentUser.getRole().getDisplayName() + " Portal");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1280, 780);
        setMinimumSize(new Dimension(1040, 660));
        setLocationRelativeTo(null);

        JPanel root = new JPanel(new BorderLayout());

        // Sidebar
        JPanel sidebar = new JPanel(new BorderLayout());
        sidebar.setPreferredSize(new Dimension(240, 0));
        sidebar.setBackground(ThemeUtil.PRIMARY_DARK);

        JPanel brandBox = new JPanel();
        brandBox.setLayout(new BoxLayout(brandBox, BoxLayout.Y_AXIS));
        brandBox.setBackground(ThemeUtil.PRIMARY_DARK);
        brandBox.setBorder(BorderFactory.createEmptyBorder(20, 18, 18, 18));

        JLabel brandName = new JLabel("CampusFlow");
        brandName.setFont(new Font("Segoe UI", Font.BOLD, 22));
        brandName.setForeground(Color.WHITE);
        JLabel roleSub = new JLabel(currentUser.getRole().getDisplayName() + " Dashboard");
        roleSub.setFont(ThemeUtil.FONT_SMALL);
        roleSub.setForeground(new Color(147, 197, 253));
        brandBox.add(brandName);
        brandBox.add(Box.createVerticalStrut(4));
        brandBox.add(roleSub);

        sidebarMenuPanel = new JPanel();
        sidebarMenuPanel.setLayout(new BoxLayout(sidebarMenuPanel, BoxLayout.Y_AXIS));
        sidebarMenuPanel.setBackground(ThemeUtil.PRIMARY_DARK);

        JPanel sidebarFooter = new JPanel(new BorderLayout());
        sidebarFooter.setBackground(ThemeUtil.PRIMARY_DARK);
        sidebarFooter.setBorder(BorderFactory.createEmptyBorder(12, 16, 16, 16));
        JLabel yearLbl = new JLabel("AY " + AppConfig.getCurrentAcademicYear());
        yearLbl.setFont(ThemeUtil.FONT_SMALL);
        yearLbl.setForeground(new Color(148, 163, 184));
        sidebarFooter.add(yearLbl, BorderLayout.WEST);

        sidebar.add(brandBox, BorderLayout.NORTH);
        sidebar.add(new JScrollPane(sidebarMenuPanel) {{
            setBorder(null);
            getViewport().setBackground(ThemeUtil.PRIMARY_DARK);
        }}, BorderLayout.CENTER);
        sidebar.add(sidebarFooter, BorderLayout.SOUTH);

        // Top Header Bar
        JPanel headerBar = new JPanel(new BorderLayout());
        headerBar.setBackground(Color.WHITE);
        headerBar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, ThemeUtil.BORDER_COLOR),
                BorderFactory.createEmptyBorder(12, 22, 12, 22)
        ));

        pageTitleLabel = new JLabel("Dashboard Overview");
        pageTitleLabel.setFont(ThemeUtil.FONT_TITLE);
        pageTitleLabel.setForeground(ThemeUtil.TEXT_PRIMARY);
        headerBar.add(pageTitleLabel, BorderLayout.WEST);

        JPanel userControls = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        userControls.setOpaque(false);

        JLabel userInfo = new JLabel(currentUser.getFullName() + " [" + currentUser.getRole().getDisplayName() + "]");
        userInfo.setFont(ThemeUtil.FONT_BODY_BOLD);
        userInfo.setForeground(ThemeUtil.TEXT_SECONDARY);

        JButton refreshBtn = ThemeUtil.secondaryButton("Refresh");
        JButton changePwBtn = ThemeUtil.secondaryButton("Change Password");
        JButton logoutBtn = ThemeUtil.dangerButton("Logout");

        refreshBtn.addActionListener(e -> refreshActivePanel());
        changePwBtn.addActionListener(e -> new ChangePasswordDialog(this, ctx.getAuthController()).setVisible(true));
        logoutBtn.addActionListener(e -> logout());

        userControls.add(userInfo);
        userControls.add(refreshBtn);
        userControls.add(changePwBtn);
        userControls.add(logoutBtn);
        headerBar.add(userControls, BorderLayout.EAST);

        // Center Card Area
        cardLayout = new CardLayout();
        contentArea = new JPanel(cardLayout);
        contentArea.setBackground(ThemeUtil.BG_CANVAS);

        JPanel mainContainer = new JPanel(new BorderLayout());
        mainContainer.add(headerBar, BorderLayout.NORTH);
        mainContainer.add(contentArea, BorderLayout.CENTER);

        root.add(sidebar, BorderLayout.WEST);
        root.add(mainContainer, BorderLayout.CENTER);
        setContentPane(root);

        registerRoleMenus();
        if (!navButtons.isEmpty()) {
            String firstKey = navButtons.keySet().iterator().next();
            navigateTo(firstKey);
        }
    }

    private void registerRoleMenus() {
        UserRole role = currentUser.getRole();
        switch (role) {
            case ADMIN -> {
                addModule("OVERVIEW", "Dashboard Overview", new AdminOverviewPanel(ctx));
                addModule("STUDENTS", "Student Management", new StudentManagementPanel(ctx));
                addModule("FACULTY", "Faculty Management", new FacultyManagementPanel(ctx));
                addModule("DEPARTMENTS", "Departments", new DepartmentManagementPanel(ctx));
                addModule("COURSES", "Courses & Enrollments", new CourseManagementPanel(ctx));
                addModule("ATTENDANCE", "Attendance", new AttendanceManagementPanel(ctx));
                addModule("FEES", "Fees & Receipts", new FeeManagementPanel(ctx));
                addModule("EXAMS", "Exams & Results", new ExamResultPanel(ctx));
                addModule("NOTICES", "Notice Board", new NoticeBoardPanel(ctx));
                addModule("REPORTS", "Reports & Analytics", new ReportsAnalyticsPanel(ctx));
                addModule("USERS", "User Accounts", new UserAccountPanel(ctx));
            }
            case FACULTY -> {
                addModule("OVERVIEW", "Faculty Overview", new FacultyOverviewPanel(ctx));
                addModule("COURSES", "My Courses & Students", new CourseManagementPanel(ctx));
                addModule("STUDENTS", "Student Directory", new StudentManagementPanel(ctx));
                addModule("ATTENDANCE", "Attendance Management", new AttendanceManagementPanel(ctx));
                addModule("EXAMS", "Exams & Marks Entry", new ExamResultPanel(ctx));
                addModule("REPORTS", "Performance & Analytics", new ReportsAnalyticsPanel(ctx));
                addModule("NOTICES", "Notice Board", new NoticeBoardPanel(ctx));
            }
            case STUDENT -> {
                addModule("OVERVIEW", "Student Overview", new StudentOverviewPanel(ctx));
                addModule("PROFILE", "My Profile", new StudentProfilePanel(ctx));
                addModule("COURSES", "My Courses", new CourseManagementPanel(ctx));
                addModule("ATTENDANCE", "My Attendance", new AttendanceManagementPanel(ctx));
                addModule("EXAMS", "Examination Results", new ExamResultPanel(ctx));
                addModule("FEES", "Fee Status & Receipts", new FeeManagementPanel(ctx));
                addModule("NOTICES", "Campus Notices", new NoticeBoardPanel(ctx));
            }
        }
    }

    private void addModule(String key, String label, JPanel panel) {
        SidebarButton btn = new SidebarButton(label);
        btn.addActionListener(e -> navigateTo(key));
        navButtons.put(key, btn);
        panels.put(key, panel);
        sidebarMenuPanel.add(btn);
        sidebarMenuPanel.add(Box.createVerticalStrut(4));
        contentArea.add(panel, key);
    }

    private void navigateTo(String key) {
        activeCardKey = key;
        cardLayout.show(contentArea, key);
        for (Map.Entry<String, SidebarButton> entry : navButtons.entrySet()) {
            boolean isActive = entry.getKey().equals(key);
            entry.getValue().setActive(isActive);
            if (isActive) {
                pageTitleLabel.setText(entry.getValue().getText());
            }
        }
        refreshActivePanel();
    }

    private void refreshActivePanel() {
        if (activeCardKey != null) {
            JPanel panel = panels.get(activeCardKey);
            if (panel instanceof RefreshablePanel refreshable) {
                refreshable.refreshData();
            }
        }
    }

    private void logout() {
        if (MessageDialog.confirm(this, "Confirm Logout", "Are you sure you want to log out of CampusFlow?")) {
            ctx.getAuthController().logout();
            new LoginFrame(ctx).setVisible(true);
            dispose();
        }
    }
}
