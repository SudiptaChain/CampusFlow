package com.campusflow.view.components;

import com.campusflow.util.ThemeUtil;

import javax.swing.*;
import java.awt.*;

/**
 * Modern KPI overview card used across Admin, Faculty, and Student dashboards.
 */
public class StatCard extends JPanel {
    private final JLabel titleLabel;
    private final JLabel valueLabel;
    private final JLabel subtitleLabel;
    private final JPanel accentBar;

    public StatCard(String title, String value, String subtitle, Color accentColor) {
        setLayout(new BorderLayout(0, 8));
        setBackground(ThemeUtil.BG_CARD);
        setBorder(ThemeUtil.cardBorder());

        accentBar = new JPanel();
        accentBar.setBackground(accentColor);
        accentBar.setPreferredSize(new Dimension(0, 4));
        add(accentBar, BorderLayout.NORTH);

        JPanel body = new JPanel();
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));
        body.setOpaque(false);

        titleLabel = new JLabel(title);
        titleLabel.setFont(ThemeUtil.FONT_SMALL);
        titleLabel.setForeground(ThemeUtil.TEXT_SECONDARY);

        valueLabel = new JLabel(value);
        valueLabel.setFont(ThemeUtil.FONT_KPI);
        valueLabel.setForeground(ThemeUtil.TEXT_PRIMARY);

        subtitleLabel = new JLabel(subtitle);
        subtitleLabel.setFont(ThemeUtil.FONT_SMALL);
        subtitleLabel.setForeground(accentColor);

        body.add(Box.createVerticalStrut(4));
        body.add(titleLabel);
        body.add(Box.createVerticalStrut(4));
        body.add(valueLabel);
        body.add(Box.createVerticalStrut(4));
        body.add(subtitleLabel);

        add(body, BorderLayout.CENTER);
    }

    public void setData(String value, String subtitle) {
        valueLabel.setText(value);
        subtitleLabel.setText(subtitle);
    }
}
