package hrms;

import hrms.db.DbInit;
import hrms.domain.Employee;
import hrms.ui.LoginDialog;
import hrms.ui.MainFrame;

import javax.swing.*;

/**
 * Main.java  —  Application Entry Point
 * package: hrms
 *
 * Launches the Swing desktop UI.
 * All seed data is loaded via hrms_schema.sql (run that first in MS SQL Server Management Studio).
 *
 * To run:
 *   mvn exec:java   OR
 *   Right-click Main.java -> Run in IntelliJ
 *
 * Before running:
 *   1. MS SQL Server must be running
 *   2. Run hrms_schema.sql in MS SQL Server Management Studio to create hr_db
 *   3. Update password in hrms/db/DbInit.java
 */
public class Main {
    public static void main(String[] args) {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) {}

        SwingUtilities.invokeLater(() -> {
            try {
                // Test DB connection on startup
                DbInit.getInstance();
            } catch (Exception e) {
                JOptionPane.showMessageDialog(null,
                    "Cannot connect to database!\n\n"
                    + "Please check:\n"
                    + "  1. MS SQL Server is running\n"
                    + "  2. hr_db schema exists\n"
                    + "  3. Password in DbInit.java is correct\n\n"
                    + "Error: " + e.getMessage(),
                    "Database Error", JOptionPane.ERROR_MESSAGE);
                System.exit(1);
            }

            Employee loggedInUser = showLogin();
            if (loggedInUser != null) {
                new MainFrame(loggedInUser).setVisible(true);
            } else {
                System.exit(0);
            }
        });
    }

    public static Employee showLogin() {
        LoginDialog loginDialog = new LoginDialog(null);
        loginDialog.setVisible(true);
        return loginDialog.getLoggedInUser();
    }
}
