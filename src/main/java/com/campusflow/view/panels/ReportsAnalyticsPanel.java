package com.campusflow.view.panels;

import com.campusflow.controller.ApplicationContext;
import com.campusflow.model.dto.AttendanceSummary;
import com.campusflow.model.dto.DashboardSummary;
import com.campusflow.model.dto.DepartmentStat;
import com.campusflow.model.dto.FeeSummary;
import com.campusflow.model.dto.PerformanceSummary;
import com.campusflow.model.dto.StudentFeeStatus;
import com.campusflow.util.DateUtil;
import com.campusflow.util.ThemeUtil;
import com.campusflow.view.components.MessageDialog;
import com.campusflow.view.components.RefreshablePanel;
import com.campusflow.view.components.StatCard;
import org.jfree.chart.ChartFactory;
import org.jfree.chart.ChartPanel;
import org.jfree.chart.JFreeChart;
import org.jfree.chart.plot.PiePlot;
import org.jfree.chart.plot.PlotOrientation;
import org.jfree.data.category.DefaultCategoryDataset;
import org.jfree.data.general.DefaultPieDataset;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.List;

/**
 * Reports and Analytics module combining JFreeChart visualizations and detailed summary tables.
 */
public class ReportsAnalyticsPanel extends JPanel implements RefreshablePanel {
    private final ApplicationContext ctx;

    private final StatCard deptCountCard;
    private final StatCard attendanceCard;
    private final StatCard passRateCard;
    private final StatCard feePendingCard;

    private final JPanel deptBarContainer;
    private final JPanel examPieContainer;

    private final DefaultTableModel deptModel;
    private final DefaultTableModel lowAttendanceModel;
    private final DefaultTableModel pendingFeeModel;

    public ReportsAnalyticsPanel(ApplicationContext ctx) {
        this.ctx = ctx;
        setLayout(new BorderLayout(14, 14));
        setBackground(ThemeUtil.BG_CANVAS);
        setBorder(BorderFactory.createEmptyBorder(18, 22, 18, 22));

        JPanel kpiGrid = new JPanel(new GridLayout(1, 4, 14, 14));
        kpiGrid.setOpaque(false);
        deptCountCard = new StatCard("Departments / Courses", "0 / 0", "Academic structure", ThemeUtil.PRIMARY);
        attendanceCard = new StatCard("Attendance Avg", "0%", "0 low alerts", ThemeUtil.ACCENT);
        passRateCard = new StatCard("Exam Pass Rate", "0%", "Avg Score: 0%", ThemeUtil.SUCCESS);
        feePendingCard = new StatCard("Pending Fees", "INR 0", "0 overdue accounts", ThemeUtil.DANGER);
        kpiGrid.add(deptCountCard);
        kpiGrid.add(attendanceCard);
        kpiGrid.add(passRateCard);
        kpiGrid.add(feePendingCard);
        add(kpiGrid, BorderLayout.NORTH);

        JTabbedPane tabs = new JTabbedPane();
        tabs.setFont(ThemeUtil.FONT_BODY_BOLD);

        // Tab 1: Visual Charts
        JPanel chartsTab = new JPanel(new GridLayout(1, 2, 14, 14));
        chartsTab.setOpaque(false);
        deptBarContainer = createCard("Department-wise Distribution");
        examPieContainer = createCard("Academic Performance (Pass vs Fail)");
        chartsTab.add(deptBarContainer);
        chartsTab.add(examPieContainer);

        // Tab 2: Department Breakdown
        JPanel deptTab = createCard("Department-wise Statistics");
        deptModel = new DefaultTableModel(new Object[]{"Dept Code", "Department Name", "Students", "Faculty", "Courses"}, 0) {
            @Override
            public boolean isCellEditable(int r, int c) { return false; }
        };
        JTable deptTable = new JTable(deptModel);
        ThemeUtil.styleTable(deptTable);
        deptTab.add(new JScrollPane(deptTable), BorderLayout.CENTER);

        // Tab 3: Low Attendance Report
        JPanel attTab = createCard("Low Attendance Report");
        lowAttendanceModel = new DefaultTableModel(new Object[]{"Student ID", "Name", "Course", "Present/Total", "Percentage"}, 0) {
            @Override
            public boolean isCellEditable(int r, int c) { return false; }
        };
        JTable attTable = new JTable(lowAttendanceModel);
        ThemeUtil.styleTable(attTable);
        attTab.add(new JScrollPane(attTable), BorderLayout.CENTER);

        // Tab 4: Pending & Overdue Fees
        JPanel feeTab = createCard("Pending & Overdue Fee Report");
        pendingFeeModel = new DefaultTableModel(new Object[]{"Student ID", "Name", "Dept", "Semester", "Pending INR", "Due Date", "Status"}, 0) {
            @Override
            public boolean isCellEditable(int r, int c) { return false; }
        };
        JTable feeTable = new JTable(pendingFeeModel);
        ThemeUtil.styleTable(feeTable);
        feeTab.add(new JScrollPane(feeTable), BorderLayout.CENTER);

        tabs.addTab("Visual Charts", chartsTab);
        tabs.addTab("Department Summary", deptTab);
        tabs.addTab("Low Attendance", attTab);
        tabs.addTab("Pending Fees", feeTab);
        add(tabs, BorderLayout.CENTER);
    }

    private JPanel createCard(String title) {
        JPanel card = new JPanel(new BorderLayout(8, 8));
        card.setBackground(ThemeUtil.BG_CARD);
        card.setBorder(ThemeUtil.cardBorder());
        JLabel lbl = new JLabel(title);
        lbl.setFont(ThemeUtil.FONT_SUBTITLE);
        card.add(lbl, BorderLayout.NORTH);
        return card;
    }

    @Override
    public void refreshData() {
        try {
            DashboardSummary summary = ctx.getReportController().getDashboardSummary();
            deptCountCard.setData(
                    summary.getTotalDepartments() + " / " + summary.getTotalCourses(),
                    summary.getTotalStudents() + " Students | " + summary.getTotalFaculty() + " Faculty"
            );
            attendanceCard.setData(
                    String.format("%.1f%%", summary.getOverallAttendanceRate()),
                    summary.getLowAttendanceStudentsCount() + " student(s) below threshold"
            );

            PerformanceSummary ps = summary.getPerformanceSummary();
            if (ps != null) {
                passRateCard.setData(
                        String.format("%.1f%%", ps.getPassPercentage()),
                        String.format("Avg: %.1f%% | High: %.1f%%", ps.getAveragePercentage(), ps.getHighestPercentage())
                );
                rebuildExamPie(ps);
            }

            FeeSummary fs = summary.getFeeSummary();
            if (fs != null) {
                feePendingCard.setData(
                        "INR " + String.format("%,.0f", fs.getTotalPending()),
                        fs.getOverdueStudentsCount() + " overdue | " + fs.getPendingStudentsCount() + " pending"
                );
            }

            deptModel.setRowCount(0);
            DefaultCategoryDataset barDataset = new DefaultCategoryDataset();
            if (summary.getDepartmentStats() != null) {
                for (DepartmentStat ds : summary.getDepartmentStats()) {
                    deptModel.addRow(new Object[]{
                            ds.getDepartmentCode(), ds.getDepartmentName(),
                            ds.getStudentCount(), ds.getFacultyCount(), ds.getCourseCount()
                    });
                    barDataset.addValue(ds.getStudentCount(), "Students", ds.getDepartmentCode());
                    barDataset.addValue(ds.getCourseCount(), "Courses", ds.getDepartmentCode());
                }
            }
            JFreeChart barChart = ChartFactory.createBarChart(
                    null, "Department", "Count", barDataset, PlotOrientation.VERTICAL, true, true, false);
            barChart.setBackgroundPaint(Color.WHITE);
            replaceCenter(deptBarContainer, new ChartPanel(barChart));

            lowAttendanceModel.setRowCount(0);
            for (AttendanceSummary a : ctx.getAttendanceController().getLowAttendanceAlerts()) {
                lowAttendanceModel.addRow(new Object[]{
                        a.getStudentCode(), a.getStudentName(), a.getCourseCode(),
                        a.getPresentCount() + " / " + a.getTotalClasses(),
                        String.format("%.2f%%", a.getAttendancePercentage())
                });
            }

            pendingFeeModel.setRowCount(0);
            List<StudentFeeStatus> pendingFees = ctx.getFeeController().getPendingAndOverdueFeeStatuses();
            for (StudentFeeStatus sfs : pendingFees) {
                pendingFeeModel.addRow(new Object[]{
                        sfs.getStudentCode(), sfs.getStudentName(), sfs.getDepartmentName(),
                        "Sem " + sfs.getSemester(), "INR " + sfs.getPendingAmount(),
                        DateUtil.formatDisplayDate(sfs.getDueDate()), sfs.getStatus()
                });
            }
        } catch (Exception ex) {
            MessageDialog.showError(this, "Failed to load analytics: " + ex.getMessage());
        }
    }

    private void rebuildExamPie(PerformanceSummary ps) {
        DefaultPieDataset<String> dataset = new DefaultPieDataset<>();
        if (ps.getTotalResults() == 0) {
            dataset.setValue("No Exam Results", 1.0);
        } else {
            dataset.setValue("Passed (" + ps.getPassCount() + ")", ps.getPassCount());
            dataset.setValue("Failed (" + ps.getFailCount() + ")", ps.getFailCount());
        }
        JFreeChart pie = ChartFactory.createPieChart(null, dataset, true, true, false);
        pie.setBackgroundPaint(Color.WHITE);
        @SuppressWarnings("unchecked")
        PiePlot<String> plot = (PiePlot<String>) pie.getPlot();
        plot.setBackgroundPaint(Color.WHITE);
        plot.setOutlineVisible(false);
        if (ps.getTotalResults() > 0) {
            plot.setSectionPaint("Passed (" + ps.getPassCount() + ")", ThemeUtil.SUCCESS);
            plot.setSectionPaint("Failed (" + ps.getFailCount() + ")", ThemeUtil.DANGER);
        }
        replaceCenter(examPieContainer, new ChartPanel(pie));
    }

    private void replaceCenter(JPanel container, Component component) {
        BorderLayout layout = (BorderLayout) container.getLayout();
        Component existing = layout.getLayoutComponent(BorderLayout.CENTER);
        if (existing != null) container.remove(existing);
        container.add(component, BorderLayout.CENTER);
        container.revalidate();
        container.repaint();
    }
}
