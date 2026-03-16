package hrms;

import hrms.ui.MainFrame;

import javax.swing.*;

/**
 * Main.java  —  Application Entry Point
 * package: hrms
 *
 * Launches the Swing desktop UI.
 * All seed data is loaded via hrms_schema.sql (run that first in MySQL Workbench).
 *
 * To run:
 *   mvn exec:java   OR
 *   Right-click Main.java -> Run in IntelliJ
 *
 * Before running:
 *   1. MySQL 8.0 must be running
 *   2. Run hrms_schema.sql in MySQL Workbench to create hrms_db
 *   3. Update password in hrms/db/DbInit.java
 */
public class Main {
    public static void main(String[] args) {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) {}

        SwingUtilities.invokeLater(() -> new MainFrame().setVisible(true));
    }
}
