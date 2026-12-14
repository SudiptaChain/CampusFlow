package com.campusflow.view.panels;

import com.campusflow.controller.ApplicationContext;
import com.campusflow.model.Course;
import com.campusflow.model.Faculty;
import com.campusflow.model.Notice;
import com.campusflow.model.dto.AttendanceSummary;
import com.campusflow.util.DateUtil;
import com.campusflow.util.SessionManager;
import com.campusflow.util.ThemeUtil;
import com.campusflow.view.components.RefreshablePanel;
import com.campusflow.view.components.StatCard;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.List;

/**
 * Faculty home dashboard showing assigned courses, enrolled students, alerts, and notices.
 */
public class FacultyOverviewPanel extends JPanel implements RefreshablePanel {
    private final ApplicationContext ctx;
    private final StatCard coursesCard;
    private final StatCard studentsCard;
    private final StatCard alertsCard;
    private final DefaultTableModel coursesModel;
    private final DefaultTableModel noticesModel;

    public FacultyOverviewPanel(ApplicationContext ctx) {
        this.ctx = ctx;
        setLayout(new BorderLayout(16, 16));
        setBackground(ThemeUtil.BG_CANVAS);
        setBorder(BorderFactory.createEmptyBorder(20, 22, 20, 22));

        JPanel kpiGrid = new JPanel(new GridLayout(1, 3, 16, 16));
        kpiGrid.setOpaque(false);
        coursesCard = new StatCard("Assigned Courses", "0", "Current academic term", ThemeUtil.PRIMARY);
        studentsCard = new StatCard("Enrolled Students", "0", "Across assigned courses", ThemeUtil.ACCENT);
        alertsCard = new StatCard("Low Attendance Alerts", "0", "Below configured threshold", ThemeUtil.DANGER);
        kpiGrid.add(coursesCard);
        kpiGrid.add(studentsCard);
        kpiGrid.add(alertsCard);
        add(kpiGrid, BorderLayout.NORTH);

        JPanel split = new JPanel(new GridLayout(2, 1, 16, 16));
        split.setOpaque(false);

        JPanel coursesCardPanel = new JPanel(new BorderLayout(8, 8));
        coursesCardPanel.setBackground(ThemeUtil.BG_CARD);
        coursesCardPanel.setBorder(ThemeUtil.cardBorder());
        JLabel cTitle = new JLabel("My Assigned Courses");
        cTitle.setFont(ThemeUtil.FONT_SUBTITLE);
        coursesCardPanel.add(cTitle, BorderLayout.NORTH);

        coursesModel = new DefaultTableModel(new Object[]{"Code", "Course Name", "Department", "Semester", "Credits", "Enrolled"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        JTable coursesTable = new JTable(coursesModel);
        ThemeUtil.styleTable(coursesTable);
        coursesCardPanel.add(new JScrollPane(coursesTable), BorderLayout.CENTER);
        split.add(coursesCardPanel);

        JPanel noticesCardPanel = new JPanel(new BorderLayout(8, 8));
        noticesCardPanel.setBackground(ThemeUtil.BG_CARD);
        noticesCardPanel.setBorder(ThemeUtil.cardBorder());
        JLabel nTitle = new JLabel("Campus Announcements");
        nTitle.setFont(ThemeUtil.FONT_SUBTITLE);
        noticesCardPanel.add(nTitle, BorderLayout.NORTH);

        noticesModel = new DefaultTableModel(new Object[]{"Title", "Category", "Publish Date", "Expiry Date"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        JTable noticesTable = new JTable(noticesModel);
        ThemeUtil.styleTable(noticesTable);
        noticesCardPanel.add(new JScrollPane(noticesTable), BorderLayout.CENTER);
        split.add(noticesCardPanel);

        add(split, BorderLayout.CENTER);
    }

    @Override
    public void refreshData() {
        try {
            Faculty faculty = SessionManager.getCurrentFaculty();
            List<Course> courses = faculty != null ? ctx.getCourseController().getCoursesForCurrentFaculty() : List.of();

            int totalEnrolled = 0;
            coursesModel.setRowCount(0);
            for (Course c : courses) {
                int enrolledCount = ctx.getCourseController().getEnrollmentsByCourse(c.getCourseId()).size();
                totalEnrolled += enrolledCount;
                coursesModel.addRow(new Object[]{
                        c.getCourseCode(), c.getCourseName(), c.getDepartmentCode(),
                        "Sem " + c.getSemester(), c.getCredits(), enrolledCount
                });
            }

            List<AttendanceSummary> alerts = ctx.getAttendanceController().getLowAttendanceAlerts();
            long myAlerts = alerts.stream()
                    .filter(a -> courses.stream().anyMatch(c -> c.getCourseId() == a.getCourseId()))
                    .count();

            coursesCard.setData(String.valueOf(courses.size()), faculty != null ? faculty.getDepartmentName() : "Faculty");
            studentsCard.setData(String.valueOf(totalEnrolled), "Total course seats");
            alertsCard.setData(String.valueOf(myAlerts), "In your courses");

            noticesModel.setRowCount(0);
            for (Notice n : ctx.getNoticeController().getNoticesForCurrentUser()) {
                noticesModel.addRow(new Object[]{
                        (n.isImportant() ? "[IMPORTANT] " : "") + n.getTitle(),
                        n.getCategory(),
                        DateUtil.formatDisplayDate(n.getPublishDate()),
                        DateUtil.formatDisplayDate(n.getExpiryDate())
                });
            }
        } catch (Exception ex) {
            coursesCard.setData("--", ex.getMessage());
        }
    }
}
