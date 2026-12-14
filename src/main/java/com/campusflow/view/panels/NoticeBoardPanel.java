package com.campusflow.view.panels;

import com.campusflow.controller.ApplicationContext;
import com.campusflow.exception.CampusFlowException;
import com.campusflow.model.Notice;
import com.campusflow.model.enums.NoticeCategory;
import com.campusflow.model.enums.NoticeTargetRole;
import com.campusflow.model.enums.UserRole;
import com.campusflow.util.DateUtil;
import com.campusflow.util.SessionManager;
import com.campusflow.util.ThemeUtil;
import com.campusflow.view.components.MessageDialog;
import com.campusflow.view.components.RefreshablePanel;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Campus Notice Board for viewing announcements and (for Admin) publishing/updating notices.
 */
public class NoticeBoardPanel extends JPanel implements RefreshablePanel {
    private final ApplicationContext ctx;
    private final DefaultTableModel tableModel;
    private final JTable table;
    private final JTextArea detailArea;
    private final JComboBox<String> categoryFilter;
    private List<Notice> allNotices = new ArrayList<>();
    private List<Notice> filteredNotices = new ArrayList<>();

    public NoticeBoardPanel(ApplicationContext ctx) {
        this.ctx = ctx;
        setLayout(new BorderLayout(14, 14));
        setBackground(ThemeUtil.BG_CANVAS);
        setBorder(BorderFactory.createEmptyBorder(18, 22, 18, 22));

        JPanel topCard = new JPanel(new BorderLayout(12, 10));
        topCard.setBackground(ThemeUtil.BG_CARD);
        topCard.setBorder(ThemeUtil.cardBorder());

        JPanel filterBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        filterBar.setOpaque(false);
        categoryFilter = new JComboBox<>();
        categoryFilter.addItem("ALL");
        for (NoticeCategory cat : NoticeCategory.values()) {
            categoryFilter.addItem(cat.name());
        }
        categoryFilter.addActionListener(e -> applyFilter());
        filterBar.add(new JLabel("Category Filter:"));
        filterBar.add(categoryFilter);

        JPanel actionBar = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actionBar.setOpaque(false);
        if (SessionManager.hasRole(UserRole.ADMIN)) {
            JButton addBtn = ThemeUtil.primaryButton("+ Publish Notice");
            JButton editBtn = ThemeUtil.secondaryButton("Edit");
            JButton delBtn = ThemeUtil.dangerButton("Delete");
            addBtn.addActionListener(e -> openNoticeDialog(null));
            editBtn.addActionListener(e -> {
                Notice n = getSelected();
                if (n != null) openNoticeDialog(n);
            });
            delBtn.addActionListener(e -> deleteSelected());
            actionBar.add(addBtn);
            actionBar.add(editBtn);
            actionBar.add(delBtn);
        }

        topCard.add(filterBar, BorderLayout.WEST);
        topCard.add(actionBar, BorderLayout.EAST);
        add(topCard, BorderLayout.NORTH);

        // Split: Notices Table + Detail Reader
        JPanel tableCard = new JPanel(new BorderLayout());
        tableCard.setBackground(ThemeUtil.BG_CARD);
        tableCard.setBorder(ThemeUtil.cardBorder());

        tableModel = new DefaultTableModel(
                new Object[]{"Priority", "Title", "Category", "Audience", "Publish Date", "Expiry Date", "Published By"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        table = new JTable(tableModel);
        ThemeUtil.styleTable(table);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.getSelectionModel().addListSelectionListener(e -> showSelectedDetails());
        tableCard.add(new JScrollPane(table), BorderLayout.CENTER);

        JPanel detailCard = new JPanel(new BorderLayout(6, 6));
        detailCard.setBackground(ThemeUtil.BG_CARD);
        detailCard.setBorder(ThemeUtil.cardBorder());
        detailCard.setPreferredSize(new Dimension(0, 180));
        JLabel detailTitle = new JLabel("Announcement Details");
        detailTitle.setFont(ThemeUtil.FONT_SUBTITLE);
        detailCard.add(detailTitle, BorderLayout.NORTH);

        detailArea = new JTextArea("Select an announcement above to read full details.");
        detailArea.setFont(ThemeUtil.FONT_BODY);
        detailArea.setLineWrap(true);
        detailArea.setWrapStyleWord(true);
        detailArea.setEditable(false);
        detailCard.add(new JScrollPane(detailArea), BorderLayout.CENTER);

        JSplitPane split = new JSplitPane(JSplitPane.VERTICAL_SPLIT, tableCard, detailCard);
        split.setResizeWeight(0.68);
        split.setBorder(null);
        add(split, BorderLayout.CENTER);
    }

    @Override
    public void refreshData() {
        try {
            allNotices = ctx.getNoticeController().getNoticesForCurrentUser();
            applyFilter();
        } catch (CampusFlowException ex) {
            MessageDialog.showError(this, ex.getMessage());
        }
    }

    private void applyFilter() {
        String selectedCat = (String) categoryFilter.getSelectedItem();
        if (selectedCat == null || "ALL".equals(selectedCat)) {
            filteredNotices = new ArrayList<>(allNotices);
        } else {
            filteredNotices = allNotices.stream()
                    .filter(n -> n.getCategory().name().equals(selectedCat))
                    .toList();
        }
        tableModel.setRowCount(0);
        for (Notice n : filteredNotices) {
            tableModel.addRow(new Object[]{
                    n.isImportant() ? "IMPORTANT" : "NORMAL",
                    n.getTitle(),
                    n.getCategory(),
                    n.getTargetRole(),
                    DateUtil.formatDisplayDate(n.getPublishDate()),
                    DateUtil.formatDisplayDate(n.getExpiryDate()),
                    n.getPublishedByName() != null ? n.getPublishedByName() : "Admin"
            });
        }
        detailArea.setText("Select an announcement above to read full details.");
    }

    private Notice getSelected() {
        int row = table.getSelectedRow();
        if (row < 0 || row >= filteredNotices.size()) {
            MessageDialog.showWarning(this, "Please select a notice.");
            return null;
        }
        return filteredNotices.get(row);
    }

    private void showSelectedDetails() {
        int row = table.getSelectedRow();
        if (row >= 0 && row < filteredNotices.size()) {
            Notice n = filteredNotices.get(row);
            detailArea.setText(String.format("%s [%s]%nPublished: %s | Expires: %s | Audience: %s%n%n%s",
                    n.getTitle(), n.getCategory(),
                    DateUtil.formatDisplayDate(n.getPublishDate()),
                    DateUtil.formatDisplayDate(n.getExpiryDate()),
                    n.getTargetRole(),
                    n.getContent()));
        }
    }

    private void deleteSelected() {
        Notice n = getSelected();
        if (n == null) return;
        if (MessageDialog.confirmDelete(this, "notice '" + n.getTitle() + "'")) {
            try {
                ctx.getNoticeController().deleteNotice(n.getNoticeId());
                refreshData();
            } catch (CampusFlowException ex) {
                MessageDialog.showError(this, ex.getMessage());
            }
        }
    }

    private void openNoticeDialog(Notice existing) {
        boolean isEdit = existing != null;
        JDialog dialog = new JDialog(SwingUtilities.getWindowAncestor(this),
                isEdit ? "Edit Notice" : "Publish Campus Announcement", Dialog.ModalityType.APPLICATION_MODAL);
        dialog.setSize(500, 440);
        dialog.setLocationRelativeTo(this);

        JPanel form = new JPanel(new GridBagLayout());
        form.setBackground(Color.WHITE);
        form.setBorder(BorderFactory.createEmptyBorder(16, 20, 16, 20));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(5, 6, 5, 6);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        JTextField titleField = new JTextField(isEdit ? existing.getTitle() : "", 22);
        JComboBox<NoticeCategory> catCombo = new JComboBox<>(NoticeCategory.values());
        if (isEdit) catCombo.setSelectedItem(existing.getCategory());
        JComboBox<NoticeTargetRole> roleCombo = new JComboBox<>(NoticeTargetRole.values());
        if (isEdit) roleCombo.setSelectedItem(existing.getTargetRole());
        JTextField pubField = new JTextField(isEdit ? DateUtil.formatDate(existing.getPublishDate()) : DateUtil.formatDate(LocalDate.now()), 14);
        JTextField expField = new JTextField(isEdit ? DateUtil.formatDate(existing.getExpiryDate()) : DateUtil.formatDate(LocalDate.now().plusDays(30)), 14);
        JCheckBox importantCheck = new JCheckBox("Highlight as Important Announcement", isEdit && existing.isImportant());
        importantCheck.setBackground(Color.WHITE);

        JTextArea contentArea = new JTextArea(isEdit ? existing.getContent() : "", 5, 22);
        contentArea.setLineWrap(true);
        contentArea.setWrapStyleWord(true);

        int r = 0;
        addRow(form, gbc, r++, "Title *:", titleField);
        addRow(form, gbc, r++, "Category *:", catCombo);
        addRow(form, gbc, r++, "Target Audience *:", roleCombo);
        addRow(form, gbc, r++, "Publish Date (YYYY-MM-DD):", pubField);
        addRow(form, gbc, r++, "Expiry Date (YYYY-MM-DD):", expField);
        addRow(form, gbc, r++, "Priority:", importantCheck);
        addRow(form, gbc, r++, "Message *:", new JScrollPane(contentArea));

        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 10));
        footer.setBackground(Color.WHITE);
        JButton cancelBtn = ThemeUtil.secondaryButton("Cancel");
        JButton saveBtn = ThemeUtil.primaryButton(isEdit ? "Update Notice" : "Publish Notice");
        cancelBtn.addActionListener(e -> dialog.dispose());
        saveBtn.addActionListener(e -> {
            try {
                Notice n = isEdit ? existing : new Notice();
                n.setTitle(titleField.getText().trim());
                n.setCategory((NoticeCategory) catCombo.getSelectedItem());
                n.setTargetRole((NoticeTargetRole) roleCombo.getSelectedItem());
                n.setPublishDate(DateUtil.parseDate(pubField.getText().trim(), "Publish date"));
                n.setExpiryDate(DateUtil.parseDate(expField.getText().trim(), "Expiry date"));
                n.setImportant(importantCheck.isSelected());
                n.setContent(contentArea.getText().trim());

                if (isEdit) {
                    ctx.getNoticeController().updateNotice(n);
                    MessageDialog.showSuccess(dialog, "Notice updated.");
                } else {
                    ctx.getNoticeController().publishNotice(n);
                    MessageDialog.showSuccess(dialog, "Announcement published.");
                }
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
        gbc.gridx = 0; gbc.gridy = row; gbc.weightx = 0.32;
        JLabel l = new JLabel(label);
        l.setFont(ThemeUtil.FONT_BODY_BOLD);
        panel.add(l, gbc);
        gbc.gridx = 1; gbc.weightx = 0.68;
        panel.add(comp, gbc);
    }
}
