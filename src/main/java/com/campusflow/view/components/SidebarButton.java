package com.campusflow.view.components;

import com.campusflow.util.ThemeUtil;

import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

/**
 * Navigation button for the dark sidebar with active state highlighting.
 */
public class SidebarButton extends JButton {
    private boolean active;

    public SidebarButton(String text) {
        super(text);
        setFont(ThemeUtil.FONT_BODY_BOLD);
        setForeground(ThemeUtil.SIDEBAR_TEXT);
        setBackground(ThemeUtil.PRIMARY_DARK);
        setHorizontalAlignment(SwingConstants.LEFT);
        setFocusPainted(false);
        setBorderPainted(false);
        setOpaque(true);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        setPreferredSize(new Dimension(220, 42));
        setBorder(BorderFactory.createEmptyBorder(8, 18, 8, 14));

        addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                if (!active) {
                    setBackground(ThemeUtil.SIDEBAR_HOVER);
                }
            }

            @Override
            public void mouseExited(MouseEvent e) {
                if (!active) {
                    setBackground(ThemeUtil.PRIMARY_DARK);
                }
            }
        });
    }

    public void setActive(boolean active) {
        this.active = active;
        if (active) {
            setBackground(ThemeUtil.SIDEBAR_ACTIVE);
            setForeground(Color.WHITE);
        } else {
            setBackground(ThemeUtil.PRIMARY_DARK);
            setForeground(ThemeUtil.SIDEBAR_TEXT);
        }
    }
}
