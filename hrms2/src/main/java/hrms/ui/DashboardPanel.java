package hrms.ui;

import hrms.domain.Employee;
import hrms.service.ReportingService;

import javax.swing.*;
import java.awt.*;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.Map;


public class DashboardPanel extends JPanel {

    private final Employee loggedInUser;
    private final ReportingService reportingService = new ReportingService();

    private JLabel totalEmployeesLabel;
    private JLabel activeEmployeesLabel;
    private JLabel inactiveEmployeesLabel;
    private JLabel presentTodayLabel;
    private JLabel absentTodayLabel;
    private JLabel pendingLeavesLabel;
    private JLabel pendingExpensesLabel;
    private JLabel totalExpenseAmountLabel;
    private JLabel attendanceRateLabel;
    private JLabel averageRatingLabel;

    public DashboardPanel(Employee loggedInUser) {
        this.loggedInUser = loggedInUser;
        setLayout(new BorderLayout(10, 10));
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        add(buildHeader(), BorderLayout.NORTH);
        add(buildDashboard(), BorderLayout.CENTER);
        add(buildFooter(), BorderLayout.SOUTH);

        refreshDashboard();
    }

    private JComponent buildHeader() {
        JPanel panel = new JPanel(new BorderLayout());
        JLabel title = new JLabel("HR Dashboard");
        title.setFont(new Font("SansSerif", Font.BOLD, 24));
        panel.add(title, BorderLayout.WEST);

        JLabel subtitle = new JLabel(loggedInUser.getFullName() + " (" + loggedInUser.getSystemRole() + ")");
        subtitle.setForeground(new Color(70, 70, 70));
        panel.add(subtitle, BorderLayout.EAST);

        return panel;
    }

    private JComponent buildDashboard() {
        JPanel dashboardPanel = new JPanel();
        dashboardPanel.setLayout(new BoxLayout(dashboardPanel, BoxLayout.Y_AXIS));

        // Calisan metrikleri
        dashboardPanel.add(buildSectionCard("Employee Overview",
                new String[]{"Total Employees", "Active Employees", "Inactive Employees"},
                new JLabel[]{totalEmployeesLabel = new JLabel("--"),
                        activeEmployeesLabel = new JLabel("--"),
                        inactiveEmployeesLabel = new JLabel("--")},
                new Color(100, 150, 200)));

        // Devam metrikleri
        dashboardPanel.add(Box.createVerticalStrut(10));
        dashboardPanel.add(buildSectionCard("Today's Attendance",
                new String[]{"Present", "Absent", "Attendance Rate (%)"},
                new JLabel[]{presentTodayLabel = new JLabel("--"),
                        absentTodayLabel = new JLabel("--"),
                        attendanceRateLabel = new JLabel("--")},
                new Color(100, 200, 150)));

        // Izin metrikleri
        dashboardPanel.add(Box.createVerticalStrut(10));
        dashboardPanel.add(buildSectionCard("Leave Management",
                new String[]{"Pending Requests"},
                new JLabel[]{pendingLeavesLabel = new JLabel("--")},
                new Color(200, 150, 100)));

        // Masraf metrikleri
        dashboardPanel.add(Box.createVerticalStrut(10));
        dashboardPanel.add(buildSectionCard("Expense Management",
                new String[]{"Pending Expenses", "Total Amount", "Average Rating"},
                new JLabel[]{pendingExpensesLabel = new JLabel("--"),
                        totalExpenseAmountLabel = new JLabel("--"),
                        averageRatingLabel = new JLabel("--")},
                new Color(200, 100, 150)));

        // Yenile butonu
        JButton refreshBtn = new JButton("🔄 Refresh Dashboard");
        refreshBtn.addActionListener(e -> refreshDashboard());
        refreshBtn.setFont(new Font("SansSerif", Font.PLAIN, 12));
        refreshBtn.setAlignmentX(Component.CENTER_ALIGNMENT);

        dashboardPanel.add(Box.createVerticalStrut(15));
        dashboardPanel.add(refreshBtn);
        dashboardPanel.add(Box.createVerticalGlue());

        JScrollPane scrollPane = new JScrollPane(dashboardPanel);
        scrollPane.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED);
        return scrollPane;
    }

    private JComponent buildSectionCard(String title, String[] labels, JLabel[] valueLabels, Color bgColor) {
        JPanel card = new JPanel();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBorder(BorderFactory.createTitledBorder(title));
        card.setBackground(new Color(245, 245, 245));
        card.setMaximumSize(new Dimension(Integer.MAX_VALUE, 120));

        JPanel gridPanel = new JPanel(new GridLayout(1, labels.length, 10, 10));
        gridPanel.setOpaque(false);

        for (int i = 0; i < labels.length; i++) {
            JPanel metricPanel = new JPanel(new BorderLayout());
            metricPanel.setBackground(bgColor);
            metricPanel.setBorder(BorderFactory.createRaisedBevelBorder());

            JLabel label = new JLabel(labels[i]);
            label.setFont(new Font("SansSerif", Font.PLAIN, 11));
            label.setForeground(Color.WHITE);

            JLabel value = valueLabels[i];
            value.setFont(new Font("SansSerif", Font.BOLD, 18));
            value.setForeground(Color.WHITE);
            value.setHorizontalAlignment(JLabel.CENTER);

            metricPanel.add(label, BorderLayout.NORTH);
            metricPanel.add(value, BorderLayout.CENTER);

            gridPanel.add(metricPanel);
        }

        card.add(gridPanel);
        return card;
    }

    private JComponent buildFooter() {
        JPanel footer = new JPanel(new BorderLayout());
        footer.setBorder(BorderFactory.createEtchedBorder());
        JLabel info = new JLabel("  Last Updated: " + java.time.LocalDateTime.now().format(
                java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss")));
        info.setFont(new Font("SansSerif", Font.PLAIN, 10));
        footer.add(info, BorderLayout.WEST);
        return footer;
    }

    private void refreshDashboard() {
        try {
            // IK metriklerini getir
            Map<String, Object> metrics = reportingService.getHRDashboardMetrics();
            totalEmployeesLabel.setText(String.valueOf(metrics.get("totalEmployees")));
            activeEmployeesLabel.setText(String.valueOf(metrics.get("activeEmployees")));
            inactiveEmployeesLabel.setText(String.valueOf(metrics.get("inactiveEmployees")));
            presentTodayLabel.setText(String.valueOf(metrics.get("presentToday")));
            absentTodayLabel.setText(String.valueOf(metrics.get("absentToday")));
            pendingLeavesLabel.setText(String.valueOf(metrics.get("pendingLeaveRequests")));
            pendingExpensesLabel.setText(String.valueOf(metrics.get("pendingExpenses")));
            totalExpenseAmountLabel.setText("₺" + String.format("%.2f", metrics.get("totalPendingAmount")));

            // Performans metriklerini getir
            Map<String, Object> performance = reportingService.getPerformanceReport();
            averageRatingLabel.setText(String.format("%.1f/5.0",
                    ((Number) performance.get("averageRating")).doubleValue()));

            // Devam oranini getir
            Map<String, Object> attendance = reportingService.getAttendanceReport(
                    LocalDate.now().minusDays(30), LocalDate.now());
            attendanceRateLabel.setText(String.format("%.1f%%",
                    ((Number) attendance.get("attendanceRate")).doubleValue()));

        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Failed to load dashboard: " + ex.getMessage(),
                    "Error", JOptionPane.ERROR_MESSAGE);
        }
    }
}


