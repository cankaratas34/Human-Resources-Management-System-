package hrms.ui;

import hrms.Main;
import hrms.db.DbInit;
import hrms.domain.Employee;
import hrms.service.ShiftService;
import hrms.singleton.AppLogger;

import javax.swing.*;
import java.awt.*;
import java.time.LocalDate;


public class MainFrame extends JFrame {

    private final AppLogger logger = AppLogger.getInstance();
    private final Employee loggedInUser;
    private final ShiftService shiftService = new ShiftService();

    // Paneller (her modul icin bir tane)
    private DashboardPanel    dashboardPanel;
    private EmployeePanel     employeePanel;
    private DepartmentPanel   departmentPanel;
    private AttendancePanel   attendancePanel;
    private ExpensePanel      expensePanel;
    private LeavePanel        leavePanel;
    private PerformancePanel  performancePanel;
    private ProjectPanel      projectPanel;
    private JLabel statusLabel;

    public MainFrame(Employee loggedInUser) {
        this.loggedInUser = loggedInUser;
        initUI();
    }

    private void initUI() {
        setTitle("HRMS — Human Resources Management System");
        setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
        setSize(1200, 750);
        setMinimumSize(new Dimension(900, 600));
        setLocationRelativeTo(null); // ekranda ortala

        // Kapanis kancasi — DB baglantisini duzgun kapat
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

        // ── Ust menu cubugu ───────────────────────────────
        setJMenuBar(buildMenuBar());

        // ── Baslik paneli ─────────────────────────────────
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(new Color(30, 50, 100));
        header.setPreferredSize(new Dimension(0, 55));

        JLabel title = new JLabel("  HRMS — Human Resources Management System");
        title.setForeground(Color.WHITE);
        title.setFont(new Font("SansSerif", Font.BOLD, 18));
        header.add(title, BorderLayout.WEST);

        JPanel eastPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        eastPanel.setBackground(new Color(30, 50, 100));

        JLabel team = new JLabel("Irem & Can  ");
        team.setForeground(new Color(180, 200, 255));
        team.setFont(new Font("SansSerif", Font.PLAIN, 12));
        eastPanel.add(team);

        JButton logoutBtn = new JButton("Logout");
        logoutBtn.setForeground(Color.BLACK);
        logoutBtn.setBackground(new Color(100, 120, 150));
        logoutBtn.setBorder(BorderFactory.createEmptyBorder(5, 10, 5, 10));
        logoutBtn.addActionListener(e -> {
            int confirm = JOptionPane.showConfirmDialog(MainFrame.this,
                "Are you sure you want to logout?", "Confirm Logout",
                JOptionPane.YES_NO_OPTION);
            if (confirm == JOptionPane.YES_OPTION) {
                MainFrame.this.dispose();
                Employee user = Main.showLogin();
                if (user != null) {
                    new MainFrame(user).setVisible(true);
                } else {
                    System.exit(0);
                }
            }
        });
        eastPanel.add(logoutBtn);

        header.add(eastPanel, BorderLayout.EAST);
        add(header, BorderLayout.NORTH);

        // ── Sekmeli panel ─────────────────────────────────
        JTabbedPane tabs = new JTabbedPane();
        tabs.setFont(new Font("SansSerif", Font.PLAIN, 13));

        dashboardPanel   = new DashboardPanel(loggedInUser);
        employeePanel    = new EmployeePanel(loggedInUser);
        departmentPanel  = new DepartmentPanel(loggedInUser);
        attendancePanel  = new AttendancePanel(loggedInUser);
        expensePanel     = new ExpensePanel(loggedInUser);
        leavePanel       = new LeavePanel(loggedInUser);
        performancePanel = new PerformancePanel(loggedInUser);
        projectPanel     = new ProjectPanel(loggedInUser);

        tabs.addTab("📊  Dashboard",    dashboardPanel);
        tabs.addTab("👥  Employees",    employeePanel);
        tabs.addTab("🏢  Departments",  departmentPanel);
        tabs.addTab("⏱  Attendance",   attendancePanel);
        tabs.addTab("💰  Expenses",     expensePanel);
        tabs.addTab("📅  Leave",        leavePanel);
        tabs.addTab("⭐  Performance",  performancePanel);
        tabs.addTab("📋  Projects",     projectPanel);

        add(tabs, BorderLayout.CENTER);

        // ── Durum cubugu ──────────────────────────────────
        JPanel statusBar = new JPanel(new FlowLayout(FlowLayout.LEFT));
        statusBar.setBorder(BorderFactory.createEtchedBorder());
        statusBar.setPreferredSize(new Dimension(0, 28));
        statusLabel = new JLabel("  Connected to hr_db  |  MS SQL Server");
        statusLabel.setFont(new Font("SansSerif", Font.PLAIN, 11));
        statusBar.add(statusLabel);
        add(statusBar, BorderLayout.SOUTH);

        showShiftAssignmentNoticeIfNeeded();
    }

    private void showShiftAssignmentNoticeIfNeeded() {
        try {
            String role = loggedInUser.getSystemRole();
            if ("ADMIN".equalsIgnoreCase(role)) {
                return;
            }

            String notice = shiftService.buildTodayAssignmentNotice(loggedInUser.getId(), LocalDate.now());
            if (notice == null || notice.isBlank()) {
                return;
            }

            if (statusLabel != null) {
                statusLabel.setText("  " + notice);
            }
            SwingUtilities.invokeLater(() -> Dialogs.info(this, notice, "Shift Notification"));
        } catch (Exception ex) {
            System.err.println("[MainFrame] Shift notification could not be shown: " + ex.getMessage());
        }
    }

    private JMenuBar buildMenuBar() {
        JMenuBar menuBar = new JMenuBar();

        JMenu fileMenu = new JMenu("File");
        JMenuItem logoutItem = new JMenuItem("Logout");
        logoutItem.addActionListener(e -> {
            int confirm = JOptionPane.showConfirmDialog(MainFrame.this,
                "Are you sure you want to logout?", "Confirm Logout",
                JOptionPane.YES_NO_OPTION);
            if (confirm == JOptionPane.YES_OPTION) {
                MainFrame.this.dispose();
                Employee user = Main.showLogin();
                if (user != null) {
                    new MainFrame(user).setVisible(true);
                } else {
                    System.exit(0);
                }
            }
        });
        fileMenu.add(logoutItem);
        fileMenu.addSeparator();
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
}
