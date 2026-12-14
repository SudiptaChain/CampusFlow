package com.campusflow.view.panels;

import com.campusflow.controller.ApplicationContext;
import com.campusflow.model.Notice;
import com.campusflow.model.dto.DashboardSummary;
import com.campusflow.model.dto.DepartmentStat;
import com.campusflow.model.dto.FeeSummary;
import com.campusflow.util.DateUtil;
import com.campusflow.util.ThemeUtil;
import com.campusflow.view.components.RefreshablePanel;
import com.campusflow.view.components.StatCard;
import org.jfree.chart.ChartFactory;
import org.jfree.chart.ChartPanel;
import org.jfree.chart.JFreeChart;
import org.jfree.chart.plot.CategoryPlot;
import org.jfree.chart.plot.PiePlot;
import org.jfree.chart.plot.PlotOrientation;
import org.jfree.data.category.DefaultCategoryDataset;
import org.jfree.data.general.DefaultPieDataset;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.math.BigDecimal;
import java.util.List;

/**
 * Administrator home dashboard with KPI cards, JFreeChart analytics, and important notices.
 */
public class AdminOverviewPanel extends JPanel implements RefreshablePanel {
    private final ApplicationContext ctx;

    private final StatCard studentsCard;
    private final StatCard facultyCard;
    private final StatCard attendanceCard;
    private final StatCard feesCard;

    private final JPanel deptChartHolder;
    private final JPanel feeChartHolder;
    private final DefaultTableModel noticeModel;

    public AdminOverviewPanel(ApplicationContext ctx) {
        this.ctx = ctx;
        setLayout(new BorderLayout(16, 16));
        setBackground(ThemeUtil.BG_CANVAS);
        setBorder(BorderFactory.createEmptyBorder(20, 22, 20, 22));

        // Top KPI Row
        JPanel kpiGrid = new JPanel(new GridLayout(1, 4, 16, 16));
        kpiGrid.setOpaque(false);
        studentsCard = new StatCard("Total Students", "0", "Across all departments", ThemeUtil.PRIMARY);
        facultyCard = new StatCard("Total Faculty", "0", "Active academic staff", ThemeUtil.ACCENT);
        attendanceCard = new StatCard("Attendance Rate", "0%", "0 low-attendance alerts", ThemeUtil.SUCCESS);
        feesCard = new StatCard("Fees Collected", "INR 0", "Pending: INR 0", ThemeUtil.WARNING);
        kpiGrid.add(studentsCard);
        kpiGrid.add(facultyCard);
        kpiGrid.add(attendanceCard);
        kpiGrid.add(feesCard);
        add(kpiGrid, BorderLayout.NORTH);

        // Center Charts Row
        JPanel chartsRow = new JPanel(new GridLayout(1, 2, 16, 16));
        chartsRow.setOpaque(false);
        deptChartHolder = createChartCard("Department-wise Student Distribution");
        feeChartHolder = createChartCard("Fee Collection Summary");
        chartsRow.add(deptChartHolder);
        chartsRow.add(feeChartHolder);
        add(chartsRow, BorderLayout.CENTER);

        // Bottom Important Notices Card
        JPanel noticesCard = new JPanel(new BorderLayout(8, 8));
        noticesCard.setBackground(ThemeUtil.BG_CARD);
        noticesCard.setBorder(ThemeUtil.cardBorder());
        noticesCard.setPreferredSize(new Dimension(0, 210));

        JLabel noticeHeader = new JLabel("Important & Recent Campus Announcements");
        noticeHeader.setFont(ThemeUtil.FONT_SUBTITLE);
        noticeHeader.setForeground(ThemeUtil.TEXT_PRIMARY);
        noticesCard.add(noticeHeader, BorderLayout.NORTH);

        noticeModel = new DefaultTableModel(new Object[]{"Title", "Category", "Target", "Publish Date", "Expiry Date"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        JTable noticeTable = new JTable(noticeModel);
        ThemeUtil.styleTable(noticeTable);
        noticesCard.add(new JScrollPane(noticeTable), BorderLayout.CENTER);
        add(noticesCard, BorderLayout.SOUTH);
    }

    private JPanel createChartCard(String title) {
        JPanel card = new JPanel(new BorderLayout(8, 8));
        card.setBackground(ThemeUtil.BG_CARD);
        card.setBorder(ThemeUtil.cardBorder());
        JLabel lbl = new JLabel(title);
        lbl.setFont(ThemeUtil.FONT_SUBTITLE);
        lbl.setForeground(ThemeUtil.TEXT_PRIMARY);
        card.add(lbl, BorderLayout.NORTH);
        return card;
    }

    @Override
    public void refreshData() {
        try {
            DashboardSummary summary = ctx.getReportController().getDashboardSummary();
            studentsCard.setData(
                    String.valueOf(summary.getTotalStudents()),
                    summary.getTotalDepartments() + " Departments | " + summary.getTotalCourses() + " Courses"
            );
            facultyCard.setData(
                    String.valueOf(summary.getTotalFaculty()),
                    "Teaching across " + summary.getTotalCourses() + " courses"
            );
            attendanceCard.setData(
                    String.format("%.1f%%", summary.getOverallAttendanceRate()),
                    summary.getLowAttendanceStudentsCount() + " student(s) below threshold"
            );

            FeeSummary fs = summary.getFeeSummary();
            BigDecimal collected = fs != null ? fs.getTotalCollected() : BigDecimal.ZERO;
            BigDecimal pending = fs != null ? fs.getTotalPending() : BigDecimal.ZERO;
            feesCard.setData(
                    "INR " + String.format("%,.0f", collected),
                    "Pending: INR " + String.format("%,.0f", pending)
            );

            rebuildDepartmentChart(summary.getDepartmentStats());
            rebuildFeeChart(collected, pending);

            noticeModel.setRowCount(0);
            List<Notice> notices = ctx.getNoticeController().getNoticesForCurrentUser();
            int limit = Math.min(6, notices.size());
            for (int i = 0; i < limit; i++) {
                Notice n = notices.get(i);
                noticeModel.addRow(new Object[]{
                        (n.isImportant() ? "[IMPORTANT] " : "") + n.getTitle(),
                        n.getCategory(),
                        n.getTargetRole(),
                        DateUtil.formatDisplayDate(n.getPublishDate()),
                        DateUtil.formatDisplayDate(n.getExpiryDate())
                });
            }
        } catch (Exception ex) {
            studentsCard.setData("--", "Error loading summary: " + ex.getMessage());
        }
    }

    private void rebuildDepartmentChart(List<DepartmentStat> stats) {
        DefaultCategoryDataset dataset = new DefaultCategoryDataset();
        if (stats != null) {
            for (DepartmentStat ds : stats) {
                dataset.addValue(ds.getStudentCount(), "Students", ds.getDepartmentCode());
                dataset.addValue(ds.getFacultyCount(), "Faculty", ds.getDepartmentCode());
            }
        }
        JFreeChart barChart = ChartFactory.createBarChart(
                null, "Department", "Count", dataset, PlotOrientation.VERTICAL, true, true, false);
        barChart.setBackgroundPaint(Color.WHITE);
        CategoryPlot plot = barChart.getCategoryPlot();
        plot.setBackgroundPaint(new Color(248, 250, 252));
        plot.setRangeGridlinePaint(ThemeUtil.BORDER_COLOR);

        ChartPanel panel = new ChartPanel(barChart);
        panel.setPreferredSize(new Dimension(380, 260));
        replaceCenter(deptChartHolder, panel);
    }

    private void rebuildFeeChart(BigDecimal collected, BigDecimal pending) {
        DefaultPieDataset<String> dataset = new DefaultPieDataset<>();
        double cVal = collected.doubleValue();
        double pVal = pending.doubleValue();
        if (cVal <= 0 && pVal <= 0) {
            dataset.setValue("No Fee Records", 1.0);
        } else {
            dataset.setValue("Collected", Math.max(0.0, cVal));
            dataset.setValue("Pending / Overdue", Math.max(0.0, pVal));
        }
        JFreeChart pieChart = ChartFactory.createPieChart(null, dataset, true, true, false);
        pieChart.setBackgroundPaint(Color.WHITE);
        @SuppressWarnings("unchecked")
        PiePlot<String> plot = (PiePlot<String>) pieChart.getPlot();
        plot.setBackgroundPaint(Color.WHITE);
        plot.setOutlineVisible(false);
        plot.setSectionPaint("Collected", ThemeUtil.SUCCESS);
        plot.setSectionPaint("Pending / Overdue", ThemeUtil.WARNING);

        ChartPanel panel = new ChartPanel(pieChart);
        panel.setPreferredSize(new Dimension(380, 260));
        replaceCenter(feeChartHolder, panel);
    }

    private void replaceCenter(JPanel container, Component component) {
        BorderLayout layout = (BorderLayout) container.getLayout();
        Component existing = layout.getLayoutComponent(BorderLayout.CENTER);
        if (existing != null) {
            container.remove(existing);
        }
        container.add(component, BorderLayout.CENTER);
        container.revalidate();
        container.repaint();
    }
}
