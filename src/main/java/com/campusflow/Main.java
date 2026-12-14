package com.campusflow;

import com.campusflow.controller.ApplicationContext;
import com.campusflow.view.LoginFrame;
import com.formdev.flatlaf.FlatLightLaf;

import javax.swing.*;
import java.awt.*;

/**
 * Entry point for CampusFlow - Smart Campus Management System.
 */
public class Main {
    public static void main(String[] args) {
        configureLookAndFeel();
        SwingUtilities.invokeLater(() -> {
            ApplicationContext context = new ApplicationContext();
            LoginFrame loginFrame = new LoginFrame(context);
            loginFrame.setVisible(true);
        });
    }

    private static void configureLookAndFeel() {
        try {
            FlatLightLaf.setup();
            UIManager.put("Button.arc", 8);
            UIManager.put("Component.arc", 8);
            UIManager.put("TextComponent.arc", 8);
            UIManager.put("TabbedPane.showTabSeparators", true);
            UIManager.put("defaultFont", new Font("Segoe UI", Font.PLAIN, 13));
        } catch (Exception ex) {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception ignored) {
                // Fall back to default Swing L&F
            }
        }
    }
}
