package com.campusflow.view.panels;

import com.campusflow.config.AppConfig;
import com.campusflow.controller.ApplicationContext;
import com.campusflow.exception.CampusFlowException;
import com.campusflow.model.Department;
import com.campusflow.model.FeePayment;
import com.campusflow.model.FeeStructure;
import com.campusflow.model.Student;
import com.campusflow.model.dto.StudentFeeStatus;
import com.campusflow.model.enums.PaymentMode;
import com.campusflow.model.enums.UserRole;
import com.campusflow.util.DateUtil;
import com.campusflow.util.SessionManager;
import com.campusflow.util.ThemeUtil;
import com.campusflow.view.components.MessageDialog;
import com.campusflow.view.components.RefreshablePanel;

import javax.swing.*;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Manages fee structures, fee payments, overdue tracking, and printable fee receipts.
 */
public class FeeManagementPanel extends JPanel implements RefreshablePanel {
    private final ApplicationContext ctx;
    private final boolean isAdmin;

    private List<Department> departments = new ArrayList<>();
    private List<FeeStructure> structures = new ArrayList<>();
    private List<Student> students = new ArrayList<>();
    private List<FeePayment> payments = new ArrayList<>();

    private DefaultTableModel structureModel;
    private JTable structureTable;

    private JComboBox<Student> payStudentCombo;
    private JComboBox<FeeStructure> payStructureCombo;
    private JTextField payAmountField;
    private JTextField payDateField;
    private JComboBox<PaymentMode> payModeCombo;
    private JTextField payRefField;
    private JTextField payRemarksField;

    private DefaultTableModel statusModel;
    private JCheckBox onlyPendingCheck;

    private DefaultTableModel paymentModel;
    private JTable paymentTable;

    public FeeManagementPanel(ApplicationContext ctx) {
        this.ctx = ctx;
        this.isAdmin = SessionManager.hasRole(UserRole.ADMIN);
        setLayout(new BorderLayout(12, 12));
        setBackground(ThemeUtil.BG_CANVAS);
        setBorder(BorderFactory.createEmptyBorder(18, 22, 18, 22));

        if (isAdmin) {
            buildAdminUI();
        } else {
            buildStudentUI();
        }
    }

    private void buildAdminUI() {
        JTabbedPane tabs = new JTabbedPane();
        tabs.setFont(ThemeUtil.FONT_BODY_BOLD);

        // Tab 1: Fee Structures
        JPanel structPanel = new JPanel(new BorderLayout(10, 10));
        structPanel.setBackground(ThemeUtil.BG_CARD);
        structPanel.setBorder(ThemeUtil.cardBorder());

        JPanel structBar = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        structBar.setOpaque(false);
        JButton addStructBtn = ThemeUtil.primaryButton("+ Define Fee Structure");
        JButton delStructBtn = ThemeUtil.dangerButton("Delete");
        structBar.add(addStructBtn);
        structBar.add(delStructBtn);
        structPanel.add(structBar, BorderLayout.NORTH);

        structureModel = new DefaultTableModel(
                new Object[]{"Department", "Semester", "Year", "Tuition", "Lab", "Library", "Exam", "Other", "Total", "Due Date"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        structureTable = new JTable(structureModel);
        ThemeUtil.styleTable(structureTable);
        structPanel.add(new JScrollPane(structureTable), BorderLayout.CENTER);

        addStructBtn.addActionListener(e -> openFeeStructureDialog());
        delStructBtn.addActionListener(e -> {
            int row = structureTable.getSelectedRow();
            if (row < 0 || row >= structures.size()) {
                MessageDialog.showWarning(this, "Select a fee structure to delete.");
                return;
            }
            FeeStructure fs = structures.get(row);
            if (MessageDialog.confirmDelete(this, fs.getDisplayTitle())) {
                try {
                    ctx.getFeeController().deleteFeeStructure(fs.getFeeStructureId());
                    refreshData();
                } catch (CampusFlowException ex) {
                    MessageDialog.showError(this, ex.getMessage());
                }
            }
        });

        // Tab 2: Record Payment
        JPanel payPanel = new JPanel(new BorderLayout(14, 14));
        payPanel.setBackground(ThemeUtil.BG_CARD);
        payPanel.setBorder(ThemeUtil.cardBorder());

        JLabel payTitle = new JLabel("Record Student Fee Payment (Internal Counter / Bank Reference)");
        payTitle.setFont(ThemeUtil.FONT_SUBTITLE);
        payPanel.add(payTitle, BorderLayout.NORTH);

        JPanel form = new JPanel(new GridBagLayout());
        form.setOpaque(false);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(6, 8, 6, 8);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        payStudentCombo = new JComboBox<>();
        payStructureCombo = new JComboBox<>();
        payAmountField = new JTextField(16);
        payDateField = new JTextField(DateUtil.formatDate(LocalDate.now()), 16);
        payModeCombo = new JComboBox<>(PaymentMode.values());
        payRefField = new JTextField(16);
        payRefField.setToolTipText("Leave blank to auto-generate unique reference");
        payRemarksField = new JTextField(16);

        int r = 0;
        addFormRow(form, gbc, r++, "Student *:", payStudentCombo);
        addFormRow(form, gbc, r++, "Fee Structure *:", payStructureCombo);
        addFormRow(form, gbc, r++, "Amount Paid (INR) *:", payAmountField);
        addFormRow(form, gbc, r++, "Payment Date (YYYY-MM-DD):", payDateField);
        addFormRow(form, gbc, r++, "Payment Mode *:", payModeCombo);
        addFormRow(form, gbc, r++, "Transaction Ref (optional):", payRefField);
        addFormRow(form, gbc, r++, "Remarks:", payRemarksField);

        JButton recordBtn = ThemeUtil.primaryButton("Record Payment & Generate Receipt");
        gbc.gridx = 1; gbc.gridy = r;
        form.add(recordBtn, gbc);
        payPanel.add(form, BorderLayout.WEST);

        recordBtn.addActionListener(e -> submitPayment());

        // Tab 3: Student Fee Statuses
        JPanel statusPanel = new JPanel(new BorderLayout(10, 10));
        statusPanel.setBackground(ThemeUtil.BG_CARD);
        statusPanel.setBorder(ThemeUtil.cardBorder());

        JPanel statusBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        statusBar.setOpaque(false);
        onlyPendingCheck = new JCheckBox("Show Pending / Overdue Only");
        onlyPendingCheck.setOpaque(false);
        onlyPendingCheck.setFont(ThemeUtil.FONT_BODY_BOLD);
        onlyPendingCheck.addActionListener(e -> loadFeeStatuses());
        statusBar.add(onlyPendingCheck);
        statusPanel.add(statusBar, BorderLayout.NORTH);

        statusModel = new DefaultTableModel(
                new Object[]{"Student ID", "Student Name", "Department", "Semester", "Total Fee", "Paid", "Pending", "Due Date", "Status"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        JTable statusTable = new JTable(statusModel);
        ThemeUtil.styleTable(statusTable);
        statusTable.setDefaultRenderer(Object.class, new FeeStatusRenderer(8));
        statusPanel.add(new JScrollPane(statusTable), BorderLayout.CENTER);

        // Tab 4: Payment History & Receipts
        JPanel historyPanel = buildPaymentHistoryPanel();

        tabs.addTab("Fee Structures", structPanel);
        tabs.addTab("Record Payment", payPanel);
        tabs.addTab("Student Fee Status", statusPanel);
        tabs.addTab("Payments & Receipts", historyPanel);
        add(tabs, BorderLayout.CENTER);
    }

    private void buildStudentUI() {
        JPanel split = new JPanel(new GridLayout(2, 1, 14, 14));
        split.setOpaque(false);

        JPanel statusPanel = new JPanel(new BorderLayout(8, 8));
        statusPanel.setBackground(ThemeUtil.BG_CARD);
        statusPanel.setBorder(ThemeUtil.cardBorder());
        JLabel sTitle = new JLabel("My Semester Fee Status");
        sTitle.setFont(ThemeUtil.FONT_SUBTITLE);
        statusPanel.add(sTitle, BorderLayout.NORTH);

        statusModel = new DefaultTableModel(
                new Object[]{"Student ID", "Student Name", "Department", "Semester", "Total Fee", "Paid", "Pending", "Due Date", "Status"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        JTable statusTable = new JTable(statusModel);
        ThemeUtil.styleTable(statusTable);
        statusTable.setDefaultRenderer(Object.class, new FeeStatusRenderer(8));
        statusPanel.add(new JScrollPane(statusTable), BorderLayout.CENTER);

        split.add(statusPanel);
        split.add(buildPaymentHistoryPanel());
        add(split, BorderLayout.CENTER);
    }

    private JPanel buildPaymentHistoryPanel() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBackground(ThemeUtil.BG_CARD);
        panel.setBorder(ThemeUtil.cardBorder());

        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        JLabel title = new JLabel("Fee Payment Transactions & Receipts");
        title.setFont(ThemeUtil.FONT_SUBTITLE);
        JButton receiptBtn = ThemeUtil.primaryButton("View / Print Receipt");
        receiptBtn.addActionListener(e -> showSelectedReceipt());
        top.add(title, BorderLayout.WEST);
        top.add(receiptBtn, BorderLayout.EAST);
        panel.add(top, BorderLayout.NORTH);

        paymentModel = new DefaultTableModel(
                new Object[]{"Receipt No", "Transaction Ref", "Student ID", "Student Name", "Semester", "Amount Paid", "Date", "Mode", "Status"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        paymentTable = new JTable(paymentModel);
        ThemeUtil.styleTable(paymentTable);
        paymentTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        panel.add(new JScrollPane(paymentTable), BorderLayout.CENTER);
        return panel;
    }

    @Override
    public void refreshData() {
        try {
            if (isAdmin) {
                departments = ctx.getDepartmentController().getAllDepartments();
                structures = ctx.getFeeController().getAllFeeStructures();
                students = ctx.getStudentController().getAllStudents();
                payments = ctx.getFeeController().getAllPayments();

                structureModel.setRowCount(0);
                payStructureCombo.removeAllItems();
                for (FeeStructure fs : structures) {
                    payStructureCombo.addItem(fs);
                    structureModel.addRow(new Object[]{
                            fs.getDepartmentCode(), "Sem " + fs.getSemester(), fs.getAcademicYear(),
                            fs.getTuitionFee(), fs.getLabFee(), fs.getLibraryFee(), fs.getExamFee(),
                            fs.getOtherFee(), fs.getTotalAmount(), DateUtil.formatDisplayDate(fs.getDueDate())
                    });
                }

                payStudentCombo.removeAllItems();
                for (Student s : students) {
                    payStudentCombo.addItem(s);
                }
                loadFeeStatuses();
            } else {
                Student current = SessionManager.getCurrentStudent();
                if (current == null) return;
                payments = ctx.getFeeController().getPaymentsByStudent(current.getStudentId());
                populateStatusModel(ctx.getFeeController().getStudentFeeStatuses(current.getStudentId()));
            }

            paymentModel.setRowCount(0);
            for (FeePayment p : payments) {
                paymentModel.addRow(new Object[]{
                        p.getReceiptNumber(), p.getTransactionRef(), p.getStudentCode(), p.getStudentName(),
                        "Sem " + p.getSemester(), "INR " + p.getAmountPaid(),
                        DateUtil.formatDisplayDate(p.getPaymentDate()), p.getPaymentMode(), p.getStatus()
                });
            }
        } catch (CampusFlowException ex) {
            MessageDialog.showError(this, ex.getMessage());
        }
    }

    private void loadFeeStatuses() {
        try {
            List<StudentFeeStatus> list = onlyPendingCheck != null && onlyPendingCheck.isSelected()
                    ? ctx.getFeeController().getPendingAndOverdueFeeStatuses()
                    : ctx.getFeeController().getAllStudentFeeStatuses();
            populateStatusModel(list);
        } catch (CampusFlowException ex) {
            MessageDialog.showError(this, ex.getMessage());
        }
    }

    private void populateStatusModel(List<StudentFeeStatus> list) {
        statusModel.setRowCount(0);
        for (StudentFeeStatus sfs : list) {
            statusModel.addRow(new Object[]{
                    sfs.getStudentCode(), sfs.getStudentName(), sfs.getDepartmentName(),
                    "Sem " + sfs.getSemester(), "INR " + sfs.getTotalFee(),
                    "INR " + sfs.getPaidAmount(), "INR " + sfs.getPendingAmount(),
                    DateUtil.formatDisplayDate(sfs.getDueDate()), sfs.getStatus()
            });
        }
    }

    private void submitPayment() {
        Student s = (Student) payStudentCombo.getSelectedItem();
        FeeStructure fs = (FeeStructure) payStructureCombo.getSelectedItem();
        if (s == null || fs == null) {
            MessageDialog.showError(this, "Please select both student and fee structure.");
            return;
        }
        try {
            BigDecimal amount = new BigDecimal(payAmountField.getText().trim());
            LocalDate date = DateUtil.parseDate(payDateField.getText().trim(), "Payment date");
            PaymentMode mode = (PaymentMode) payModeCombo.getSelectedItem();
            FeePayment saved = ctx.getFeeController().recordPayment(
                    s.getStudentId(), fs.getFeeStructureId(), amount, date, mode,
                    payRefField.getText().trim(), payRemarksField.getText().trim());
            refreshData();
            showReceiptDialog(saved);
            payAmountField.setText("");
            payRefField.setText("");
            payRemarksField.setText("");
        } catch (NumberFormatException nfe) {
            MessageDialog.showError(this, "Please enter a valid numeric payment amount.");
        } catch (CampusFlowException ex) {
            MessageDialog.showError(this, ex.getMessage());
        }
    }

    private void showSelectedReceipt() {
        int row = paymentTable.getSelectedRow();
        if (row < 0 || row >= payments.size()) {
            MessageDialog.showWarning(this, "Please select a payment record to view its receipt.");
            return;
        }
        showReceiptDialog(payments.get(row));
    }

    private void showReceiptDialog(FeePayment payment) {
        JDialog dialog = new JDialog(SwingUtilities.getWindowAncestor(this),
                "Fee Receipt - " + payment.getReceiptNumber(), Dialog.ModalityType.APPLICATION_MODAL);
        dialog.setSize(520, 420);
        dialog.setLocationRelativeTo(this);

        JTextArea area = new JTextArea(ctx.getFeeController().generateReceiptText(payment));
        area.setFont(new Font("Consolas", Font.PLAIN, 13));
        area.setEditable(false);
        area.setBorder(BorderFactory.createEmptyBorder(12, 14, 12, 14));

        JButton closeBtn = ThemeUtil.primaryButton("Close");
        closeBtn.addActionListener(e -> dialog.dispose());
        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        footer.add(closeBtn);

        dialog.setLayout(new BorderLayout());
        dialog.add(new JScrollPane(area), BorderLayout.CENTER);
        dialog.add(footer, BorderLayout.SOUTH);
        dialog.setVisible(true);
    }

    private void openFeeStructureDialog() {
        JDialog dialog = new JDialog(SwingUtilities.getWindowAncestor(this),
                "Define Fee Structure", Dialog.ModalityType.APPLICATION_MODAL);
        dialog.setSize(460, 430);
        dialog.setLocationRelativeTo(this);

        JPanel form = new JPanel(new GridBagLayout());
        form.setBackground(Color.WHITE);
        form.setBorder(BorderFactory.createEmptyBorder(16, 20, 16, 20));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(5, 6, 5, 6);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        JComboBox<Department> deptCombo = new JComboBox<>(departments.toArray(new Department[0]));
        JSpinner semSpinner = new JSpinner(new SpinnerNumberModel(1, 1, 8, 1));
        JTextField yearField = new JTextField(AppConfig.getCurrentAcademicYear(), 14);
        JTextField tuitionField = new JTextField("45000", 14);
        JTextField labField = new JTextField("5000", 14);
        JTextField libField = new JTextField("2000", 14);
        JTextField examField = new JTextField("2000", 14);
        JTextField otherField = new JTextField("1000", 14);
        JTextField dueField = new JTextField(DateUtil.formatDate(LocalDate.now().plusDays(30)), 14);

        int r = 0;
        addFormRow(form, gbc, r++, "Department *:", deptCombo);
        addFormRow(form, gbc, r++, "Semester (1-8) *:", semSpinner);
        addFormRow(form, gbc, r++, "Academic Year *:", yearField);
        addFormRow(form, gbc, r++, "Tuition Fee:", tuitionField);
        addFormRow(form, gbc, r++, "Lab Fee:", labField);
        addFormRow(form, gbc, r++, "Library Fee:", libField);
        addFormRow(form, gbc, r++, "Exam Fee:", examField);
        addFormRow(form, gbc, r++, "Other Fee:", otherField);
        addFormRow(form, gbc, r++, "Due Date (YYYY-MM-DD):", dueField);

        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 10));
        footer.setBackground(Color.WHITE);
        JButton cancelBtn = ThemeUtil.secondaryButton("Cancel");
        JButton saveBtn = ThemeUtil.primaryButton("Save Structure");
        cancelBtn.addActionListener(e -> dialog.dispose());
        saveBtn.addActionListener(e -> {
            try {
                Department dept = (Department) deptCombo.getSelectedItem();
                if (dept == null) return;
                FeeStructure fs = new FeeStructure();
                fs.setDepartmentId(dept.getDepartmentId());
                fs.setSemester((Integer) semSpinner.getValue());
                fs.setAcademicYear(yearField.getText().trim());
                fs.setTuitionFee(new BigDecimal(tuitionField.getText().trim()));
                fs.setLabFee(new BigDecimal(labField.getText().trim()));
                fs.setLibraryFee(new BigDecimal(libField.getText().trim()));
                fs.setExamFee(new BigDecimal(examField.getText().trim()));
                fs.setOtherFee(new BigDecimal(otherField.getText().trim()));
                fs.setDueDate(DateUtil.parseDate(dueField.getText().trim(), "Due date"));
                ctx.getFeeController().saveFeeStructure(fs);
                MessageDialog.showSuccess(dialog, "Fee structure saved (Total: INR " + fs.getTotalAmount() + ").");
                dialog.dispose();
                refreshData();
            } catch (NumberFormatException nfe) {
                MessageDialog.showError(dialog, "All fee amounts must be valid numbers.");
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

    private void addFormRow(JPanel panel, GridBagConstraints gbc, int row, String label, JComponent comp) {
        gbc.gridx = 0; gbc.gridy = row; gbc.weightx = 0.35;
        JLabel l = new JLabel(label);
        l.setFont(ThemeUtil.FONT_BODY_BOLD);
        panel.add(l, gbc);
        gbc.gridx = 1; gbc.weightx = 0.65;
        comp.setFont(ThemeUtil.FONT_BODY);
        panel.add(comp, gbc);
    }

    private static class FeeStatusRenderer extends DefaultTableCellRenderer {
        private final int statusCol;

        FeeStatusRenderer(int statusCol) {
            this.statusCol = statusCol;
        }

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                       boolean hasFocus, int row, int column) {
            Component c = super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
            if (!isSelected) {
                String status = String.valueOf(table.getModel().getValueAt(row, statusCol));
                switch (status) {
                    case "PAID" -> {
                        c.setBackground(ThemeUtil.SUCCESS_BG);
                        c.setForeground(ThemeUtil.SUCCESS);
                    }
                    case "OVERDUE" -> {
                        c.setBackground(ThemeUtil.DANGER_BG);
                        c.setForeground(ThemeUtil.DANGER);
                    }
                    case "PARTIAL", "PENDING" -> {
                        c.setBackground(ThemeUtil.WARNING_BG);
                        c.setForeground(ThemeUtil.WARNING);
                    }
                    default -> {
                        c.setBackground(Color.WHITE);
                        c.setForeground(ThemeUtil.TEXT_PRIMARY);
                    }
                }
            }
            return c;
        }
    }
}
