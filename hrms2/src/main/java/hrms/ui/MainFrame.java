package hrms.ui;

import hrms.db.DbInit;
import hrms.singleton.AppLogger;

import javax.swing.*;
import java.awt.*;

/**
 * MainFrame.java  —  Swing Main Window
 * package: hrms.ui
 * Week 5: Swing MVC Architecture
 *
 * Tabbed interface with panels for each module:
 *   - Employees
 *   - Departments
 *   - Leave Requests
 *   - Performance
 *   - Projects
 */
public class MainFrame extends JFrame {

    private final AppLogger logger = AppLogger.getInstance();

    // Panels (one per module)
    private EmployeePanel     employeePanel;
    private DepartmentPanel   departmentPanel;
    private LeavePanel        leavePanel;
    private PerformancePanel  performancePanel;
    private ProjectPanel      projectPanel;

    public MainFrame() {
        initUI();
    }

    private void initUI() {
        setTitle("HRMS — Human Resources Management System");
        setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
        setSize(1200, 750);
        setMinimumSize(new Dimension(900, 600));
        setLocationRelativeTo(null); // centre on screen

        // Shutdown hook — close DB cleanly
        addWindowListener(new java.awt.event.WindowAdapter() {
            @Override
            public void windowClosing(java.awt.event.WindowEvent e) {
                int confirm = JOptionPane.showConfirmDialog(
                    MainFrame.this,
                    "Exit HRMS?", "Confirm Exit",
                    JOptionPane.YES_NO_OPTION);
                if (confirm == JOptionPane.YES_OPTION) {
                    DbInit.getInstance().close();
                    System.exit(0);
                }
            }
        });

        // ── Top menu bar ──────────────────────────────────
        setJMenuBar(buildMenuBar());

        // ── Header panel ──────────────────────────────────
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(new Color(30, 50, 100));
        header.setPreferredSize(new Dimension(0, 55));

        JLabel title = new JLabel("  HRMS — Human Resources Management System");
        title.setForeground(Color.WHITE);
        title.setFont(new Font("SansSerif", Font.BOLD, 18));
        header.add(title, BorderLayout.WEST);

        JLabel team = new JLabel("Irem & Can  ");
        team.setForeground(new Color(180, 200, 255));
        team.setFont(new Font("SansSerif", Font.PLAIN, 12));
        header.add(team, BorderLayout.EAST);
        add(header, BorderLayout.NORTH);

        // ── Tabbed pane ───────────────────────────────────
        JTabbedPane tabs = new JTabbedPane();
        tabs.setFont(new Font("SansSerif", Font.PLAIN, 13));

        employeePanel    = new EmployeePanel();
        departmentPanel  = new DepartmentPanel();
        leavePanel       = new LeavePanel();
        performancePanel = new PerformancePanel();
        projectPanel     = new ProjectPanel();

        tabs.addTab("👥  Employees",    employeePanel);
        tabs.addTab("🏢  Departments",  departmentPanel);
        tabs.addTab("📅  Leave",        leavePanel);
        tabs.addTab("⭐  Performance",  performancePanel);
        tabs.addTab("📋  Projects",     projectPanel);

        add(tabs, BorderLayout.CENTER);

        // ── Status bar ────────────────────────────────────
        JPanel statusBar = new JPanel(new FlowLayout(FlowLayout.LEFT));
        statusBar.setBorder(BorderFactory.createEtchedBorder());
        statusBar.setPreferredSize(new Dimension(0, 28));
        JLabel status = new JLabel("  Connected to hrms_db  |  MySQL 8.0");
        status.setFont(new Font("SansSerif", Font.PLAIN, 11));
        statusBar.add(status);
        add(statusBar, BorderLayout.SOUTH);
    }

    private JMenuBar buildMenuBar() {
        JMenuBar menuBar = new JMenuBar();

        JMenu fileMenu = new JMenu("File");
        JMenuItem exitItem = new JMenuItem("Exit");
        exitItem.addActionListener(e -> dispatchEvent(
            new java.awt.event.WindowEvent(this,
                java.awt.event.WindowEvent.WINDOW_CLOSING)));
        fileMenu.add(exitItem);

        JMenu helpMenu = new JMenu("Help");
        JMenuItem aboutItem = new JMenuItem("About");
        aboutItem.addActionListener(e -> JOptionPane.showMessageDialog(this,
            "HRMS Desktop Application\n"
            + "YOBİ1102 Advanced Java for Information Management\n"
            + "Spring 2026\n\nTeam: Irem & Can",
            "About", JOptionPane.INFORMATION_MESSAGE));
        helpMenu.add(aboutItem);

        menuBar.add(fileMenu);
        menuBar.add(helpMenu);
        return menuBar;
    }

    // ── Entry point ───────────────────────────────────────
    public static void main(String[] args) {
        // Use system look-and-feel for native appearance
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) {}

        // All Swing operations on the Event Dispatch Thread
        SwingUtilities.invokeLater(() -> {
            try {
                // Test DB connection on startup
                DbInit.getInstance();
            } catch (Exception e) {
                JOptionPane.showMessageDialog(null,
                    "Cannot connect to database!\n\n"
                    + "Please check:\n"
                    + "  1. MySQL is running\n"
                    + "  2. hrms_db schema exists\n"
                    + "  3. Password in DbInit.java is correct\n\n"
                    + "Error: " + e.getMessage(),
                    "Database Error", JOptionPane.ERROR_MESSAGE);
                System.exit(1);
            }
            new MainFrame().setVisible(true);
        });
    }
}
