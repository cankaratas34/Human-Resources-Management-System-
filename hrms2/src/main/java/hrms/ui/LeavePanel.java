package hrms.ui;

import hrms.domain.*;
import hrms.dao.LeaveRequestDAO;
import hrms.factory.LeaveRequestFactory;
import hrms.service.EmployeeService;
import hrms.service.LeaveService;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;


public class LeavePanel extends JPanel {

    private final LeaveService    leaveService = new LeaveService();
    private final EmployeeService empService   = new EmployeeService();
    private final Employee        loggedInUser;

    private JTable            requestTable;
    private DefaultTableModel requestModel;
    private JTable            notificationTable;
    private DefaultTableModel notificationModel;
    private JTabbedPane       tabbedPane;
    private List<ManagerNotification> currentNotifications = new ArrayList<>();

    public LeavePanel(Employee loggedInUser) {
        this.loggedInUser = loggedInUser;
        setLayout(new BorderLayout(8, 8));
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        buildUI();
        loadPending();
        if (isManagerOrAdmin()) {
            loadNotifications();
        }
    }

    private void buildUI() {
        // Sekmeli arayuzu olustur
        tabbedPane = new JTabbedPane();

        // Sekme 1: Talepler
        tabbedPane.addTab("Leave Requests", buildRequestPanel());

        // Sekme 2: Bildirimler (yalnizca yoneticiler)
        if (isManagerOrAdmin()) {
            tabbedPane.addTab("Notifications", buildNotificationPanel());
        }

        add(tabbedPane, BorderLayout.CENTER);
    }

    private JPanel buildRequestPanel() {
        JPanel topPanel = new JPanel(new BorderLayout());
        topPanel.setBorder(BorderFactory.createTitledBorder("Leave Requests"));

        String[] reqCols = {"ID", "Employee", "Type", "Start", "End", "Days", "Reason", "Status"};
        requestModel = new DefaultTableModel(reqCols, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        requestTable = new JTable(requestModel);
        requestTable.setRowHeight(24);
        requestTable.setFont(new Font("SansSerif", Font.PLAIN, 12));
        requestTable.getTableHeader().setFont(new Font("SansSerif", Font.BOLD, 12));
        requestTable.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseClicked(java.awt.event.MouseEvent evt) {
                if (evt.getClickCount() == 2) {
                    int row = requestTable.getSelectedRow();
                    if (row >= 0) showRequestDetails(row);
                }
            }
        });

        JPanel reqToolbar = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 4));
        JButton btnRequest  = new JButton("➕  New Request");
        JButton btnApprove  = new JButton("✅  Approve");
        JButton btnReject   = new JButton("❌  Reject");
        JButton btnRefresh  = new JButton("🔄  Refresh");
        JButton btnBalance  = new JButton("📊  View Balance");
        JButton btnDetails  = new JButton("📋  Details");

        btnRequest.addActionListener(e -> showRequestDialog());
        btnApprove.addActionListener(e -> showApprovalDialog());
        btnReject.addActionListener(e -> showRejectionDialog());
        btnRefresh.addActionListener(e -> {
            loadPending();
            if (isManagerOrAdmin()) loadNotifications();
        });
        btnBalance.addActionListener(e -> showBalanceDialog());
        btnDetails.addActionListener(e -> {
            int row = requestTable.getSelectedRow();
            if (row >= 0) showRequestDetails(row);
            else showError("Select a request first.");
        });

        reqToolbar.add(btnRequest);
        reqToolbar.add(btnApprove);
        reqToolbar.add(btnReject);
        reqToolbar.add(btnDetails);
        reqToolbar.add(btnRefresh);
        reqToolbar.add(btnBalance);

        // Onay butonlarini yalnizca yoneticiler icin etkinlestir
        if (!isManager()) {
            btnApprove.setEnabled(false);
            btnReject.setEnabled(false);
        }

        topPanel.add(reqToolbar, BorderLayout.NORTH);
        topPanel.add(new JScrollPane(requestTable), BorderLayout.CENTER);

        return topPanel;
    }

    private JPanel buildNotificationPanel() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBorder(BorderFactory.createTitledBorder("Manager Notifications"));

        String[] notifCols = {"ReqID", "From", "Leave Type", "Period", "Type", "Read", "Date"};
        notificationModel = new DefaultTableModel(notifCols, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        notificationTable = new JTable(notificationModel);
        notificationTable.setRowHeight(24);
        notificationTable.setFont(new Font("SansSerif", Font.PLAIN, 11));
        notificationTable.getTableHeader().setFont(new Font("SansSerif", Font.BOLD, 12));
        notificationTable.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseClicked(java.awt.event.MouseEvent evt) {
                if (evt.getClickCount() == 2) {
                    int row = notificationTable.getSelectedRow();
                    if (row >= 0) showNotificationDetails(row);
                }
            }
        });

        JPanel notifToolbar = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 4));
        JButton btnMarkRead = new JButton("✔ Mark as Read");
        JButton btnViewDetails = new JButton("📋 View Details");
        JButton btnRefresh = new JButton("🔄 Refresh");

        btnMarkRead.addActionListener(e -> markSelectedNotificationAsRead());
        btnViewDetails.addActionListener(e -> {
            int row = notificationTable.getSelectedRow();
            if (row >= 0) showNotificationDetails(row);
            else showError("Select a notification first.");
        });
        btnRefresh.addActionListener(e -> loadNotifications());

        notifToolbar.add(btnMarkRead);
        notifToolbar.add(btnViewDetails);
        notifToolbar.add(btnRefresh);

        panel.add(notifToolbar, BorderLayout.NORTH);
        panel.add(new JScrollPane(notificationTable), BorderLayout.CENTER);

        return panel;
    }

    private void loadPending() {
        requestModel.setRowCount(0);
        try {
            List<LeaveRequest> requests;

            if (isAdmin()) {
                // Admin tum bekleyen talepleri gorur
                requests = leaveService.getPendingRequests();
            } else if (isSecondApprover()) {
                // IK sadece ikinci seviyedeki bekleyen talepleri gorur (1. seviye onayli)
                requests = leaveService.getPendingForHRManager(loggedInUser.getId());
            } else if (isManager()) {
                // Departman yoneticisi, etkin ilk onaylayici oldugu talepleri gorur
                requests = leaveService.getPendingForDepartmentManager(loggedInUser.getId());
            } else {
                // Normal calisan: kendi tum taleplerini goster (tum durumlar)
                requests = leaveService.getByEmployee(loggedInUser.getId());
            }

            for (LeaveRequest r : requests) {
                requestModel.addRow(new Object[]{
                    r.getId(),
                    r.getEmployee().getFullName(),
                    r.getLeaveType(),
                    r.getStartDate(), r.getEndDate(),
                    r.getTotalDays(),
                    r.getReason(),
                    r.getStatus()
                });
            }
        } catch (Exception ex) {
            System.err.println("[LeavePanel] Could not load requests: " + ex.getMessage());
        }
    }

    private void loadNotifications() {
        if (!isManagerOrAdmin() || notificationModel == null) return;

        notificationModel.setRowCount(0);
        currentNotifications = new ArrayList<>();
        try {
            List<ManagerNotification> notifications = leaveService.getManagerNotifications(loggedInUser.getId());
            currentNotifications.addAll(notifications);

            for (ManagerNotification n : notifications) {
                LeaveRequest req = n.getLeaveRequest();
                if (req == null) continue;

                notificationModel.addRow(new Object[]{
                    req.getId(),
                    req.getEmployee().getFullName(),
                    req.getLeaveType(),
                    req.getStartDate() + " to " + req.getEndDate(),
                    n.getNotificationType(),
                    n.isRead() ? "Read" : "Unread",
                    n.getCreatedAt()
                });
            }
        } catch (Exception ex) {
            // Bildirim tablosu henuz yoksa sessizce devam et
            System.err.println("[LeavePanel] Warning: Could not load notifications. DB schema may not be updated. " + ex.getMessage());
        }
    }

    private void showRequestDialog() {
        try {
            String[] types = {"ANNUAL_LEAVE","SICK_LEAVE","CASUAL_LEAVE","PRIVILEGE_LEAVE"};
            JComboBox<String> cbType = new JComboBox<>(types);

            JTextField startField = new JTextField(LocalDate.now().toString(), 12);
            JTextField endField   = new JTextField(LocalDate.now().toString(), 12);
            JTextField reason     = new JTextField(20);

            JPanel form = new JPanel(new GridLayout(0, 2, 6, 6));

            JComboBox<Employee> cbEmp = null;
            if (isAdmin()) {
                List<Employee> employees = empService.getAllActive();
                if (employees.isEmpty()) { showError("No employees found."); return; }

                cbEmp = new JComboBox<>(employees.toArray(new Employee[0]));
                cbEmp.setRenderer((list, value, idx, sel, focus) ->
                    new JLabel(value == null ? "" : value.getFullName()));
                form.add(new JLabel("Employee:")); form.add(cbEmp);
            }

            form.add(new JLabel("Leave Type:"));           form.add(cbType);
            form.add(new JLabel("Start (yyyy-mm-dd):"));  form.add(startField);
            form.add(new JLabel("End (yyyy-mm-dd):"));    form.add(endField);
            form.add(new JLabel("Reason:"));               form.add(reason);

            int res = Dialogs.confirmOkCancel(this, form, "New Leave Request");
            if (res != JOptionPane.OK_OPTION) return;

            Employee emp = isAdmin() ? (Employee) cbEmp.getSelectedItem() : loggedInUser;

            // Guncel yonetici referansi icin calisani DB'den yeniden yukle
            try {
                Employee freshEmp = empService.findById(emp.getId());
                if (freshEmp != null) emp = freshEmp;
            } catch (Exception ignored) {}

            String leaveType = cbType.getSelectedItem() != null ? cbType.getSelectedItem().toString() : "ANNUAL_LEAVE";
            LeaveRequest req = LeaveRequestFactory.create(
                emp,
                leaveType,
                LocalDate.parse(startField.getText().trim()),
                LocalDate.parse(endField.getText().trim()),
                reason.getText().trim());

            leaveService.submitRequest(req);
            Dialogs.success(this,
                "Leave request submitted!\nID: " + req.getId()
                + "\nTotal days: " + req.getTotalDays()
                + "\n\nYour manager will review this request.");
            loadPending();

        } catch (Exception ex) {
            showError("Error: " + ex.getMessage());
        }
    }

    private void showApprovalDialog() {
        int row = requestTable.getSelectedRow();
        if (row < 0) { showError("Select a request first."); return; }

        Long reqId = (Long) requestModel.getValueAt(row, 0);
        try {
            LeaveRequestDAO leaveDAO = new LeaveRequestDAO();
            LeaveRequest req = leaveDAO.findById(reqId);
            if (req == null) { showError("Request not found."); return; }

            JTextField reasonField = new JTextField(30);
            JPanel form = new JPanel(new GridLayout(0, 2, 6, 6));
            form.add(new JLabel("Reason (optional):"));
            form.add(reasonField);

            int res = Dialogs.confirmOkCancel(this, form, "Approve Request");
            if (res != JOptionPane.OK_OPTION) return;

            if (isFirstApprover(req)) {
                leaveService.approveFirstLevel(req, loggedInUser, reasonField.getText().trim());
                Dialogs.success(this,
                    "Request approved by department!\nForwarded to HR for final approval.");
            } else if (isSecondApprover()) {
                leaveService.approveSecondLevel(req, loggedInUser, reasonField.getText().trim());
                Dialogs.success(this,
                    "Final approval complete!\nLeave balance will be deducted automatically.");
            }
            loadPending();
            if (isManagerOrAdmin()) loadNotifications();

        } catch (Exception ex) {
            showError("Error: " + ex.getMessage());
        }
    }

    private void showRejectionDialog() {
        int row = requestTable.getSelectedRow();
        if (row < 0) { showError("Select a request first."); return; }

        Long reqId = (Long) requestModel.getValueAt(row, 0);
        try {
            LeaveRequestDAO leaveDAO = new LeaveRequestDAO();
            LeaveRequest req = leaveDAO.findById(reqId);
            if (req == null) { showError("Request not found."); return; }

            JTextField reasonField = new JTextField(30);
            JPanel form = new JPanel(new GridLayout(0, 2, 6, 6));
            form.add(new JLabel("Reason for rejection:"));
            form.add(reasonField);

            int res = Dialogs.confirmOkCancel(this, form, "Reject Request");
            if (res != JOptionPane.OK_OPTION) return;

            if (reasonField.getText().trim().isEmpty()) {
                showError("Please provide a reason for rejection.");
                return;
            }

            if (isFirstApprover(req)) {
                leaveService.rejectFirstLevel(req, loggedInUser, reasonField.getText().trim());
            } else if (isSecondApprover()) {
                leaveService.rejectSecondLevel(req, loggedInUser, reasonField.getText().trim());
            }

            Dialogs.info(this, "Request rejected.");
            loadPending();
            if (isManagerOrAdmin()) loadNotifications();

        } catch (Exception ex) {
            showError("Error: " + ex.getMessage());
        }
    }

    private void showRequestDetails(int row) {
        try {
            Long reqId = (Long) requestModel.getValueAt(row, 0);
            LeaveRequestDAO leaveDAO = new LeaveRequestDAO();
            LeaveRequest req = leaveDAO.findById(reqId);
            if (req == null) return;

            List<LeaveApprovalWorkflow> workflows = leaveService.getApprovalHistory(reqId);

            StringBuilder details = new StringBuilder();
            details.append("Request ID: ").append(req.getId()).append("\n");
            details.append("Employee: ").append(req.getEmployee().getFullName()).append("\n");
            details.append("Leave Type: ").append(req.getLeaveType()).append("\n");
            details.append("Period: ").append(req.getStartDate()).append(" to ").append(req.getEndDate()).append("\n");
            details.append("Days: ").append(req.getTotalDays()).append("\n");
            details.append("Reason: ").append(req.getReason()).append("\n");
            details.append("Current Status: ").append(req.getStatus()).append("\n\n");

            details.append("=== Approval History ===\n");
            if (workflows.isEmpty()) {
                details.append("No approval history yet.\n");
            } else {
                for (LeaveApprovalWorkflow wf : workflows) {
                    details.append("[Level ").append(wf.getApprovalLevel()).append("] ")
                        .append(wf.getApprover().getFullName()).append(": ")
                        .append(wf.getAction()).append(" (").append(wf.getCreatedAt()).append(")\n");
                    if (wf.getReason() != null && !wf.getReason().isEmpty()) {
                        details.append("  Reason: ").append(wf.getReason()).append("\n");
                    }
                }
            }

            JTextArea textArea = new JTextArea(details.toString());
            textArea.setEditable(false);
            textArea.setFont(new Font("Monospaced", Font.PLAIN, 11));
            JScrollPane scrollPane = new JScrollPane(textArea);
            scrollPane.setPreferredSize(new Dimension(500, 300));

            Dialogs.info(this, scrollPane, "Request Details");
        } catch (Exception ex) {
            showError("Error loading details: " + ex.getMessage());
        }
    }

    private void showNotificationDetails(int row) {
        try {
            if (row < 0 || row >= currentNotifications.size()) return;

            ManagerNotification notification = currentNotifications.get(row);
            Long notifId = notification.getId();
            LeaveRequest req = notification.getLeaveRequest();
            if (req == null || req.getId() == null) {
                showError("Request not found.");
                return;
            }
            Long reqId = req.getId();

            List<LeaveApprovalWorkflow> workflows = leaveService.getApprovalHistory(reqId);

            StringBuilder details = new StringBuilder();
            details.append("Request ID: ").append(req.getId()).append("\n");
            details.append("Employee: ").append(req.getEmployee().getFullName()).append("\n");
            details.append("Leave Type: ").append(req.getLeaveType()).append("\n");
            details.append("Period: ").append(req.getStartDate()).append(" to ").append(req.getEndDate()).append("\n");
            details.append("Days: ").append(req.getTotalDays()).append("\n");
            details.append("Reason: ").append(req.getReason()).append("\n");
            details.append("Current Status: ").append(req.getStatus()).append("\n\n");

            details.append("=== Approval History ===\n");
            if (workflows.isEmpty()) {
                details.append("No approval history yet.\n");
            } else {
                for (LeaveApprovalWorkflow wf : workflows) {
                    details.append("[Level ").append(wf.getApprovalLevel()).append("] ")
                        .append(wf.getApprover().getFullName()).append(": ")
                        .append(wf.getAction()).append(" (").append(wf.getCreatedAt()).append(")\n");
                    if (wf.getReason() != null && !wf.getReason().isEmpty()) {
                        details.append("  Reason: ").append(wf.getReason()).append("\n");
                    }
                }
            }

            JTextArea textArea = new JTextArea(details.toString());
            textArea.setEditable(false);
            textArea.setFont(new Font("Monospaced", Font.PLAIN, 11));
            JScrollPane scrollPane = new JScrollPane(textArea);
            scrollPane.setPreferredSize(new Dimension(500, 300));

            Dialogs.info(this, scrollPane, "Request Details");

            if (notifId != null) {
                try {
                    leaveService.markNotificationAsRead(notifId);
                    loadNotifications();
                } catch (Exception ignored) {}
            }
        } catch (Exception ex) {
            showError("Error: " + ex.getMessage());
        }
    }

    private void markSelectedNotificationAsRead() {
        int row = notificationTable.getSelectedRow();
        if (row < 0) { showError("Select a notification first."); return; }

        try {
            if (row >= currentNotifications.size()) {
                showError("Notification row is out of sync. Please refresh.");
                return;
            }
            Long notifId = currentNotifications.get(row).getId();
            if (notifId == null) {
                showError("Notification ID not found.");
                return;
            }
            leaveService.markNotificationAsRead(notifId);
            loadNotifications();
        } catch (Exception ex) {
            showError("Error: " + ex.getMessage());
        }
    }

    private void showBalanceDialog() {
        try {
            Employee emp;
            if (isAdmin()) {
                List<Employee> employees = empService.getAllForReportingSelection();
                JComboBox<Employee> cbEmp = new JComboBox<>(employees.toArray(new Employee[0]));
                cbEmp.setRenderer((list, value, idx, sel, focus) ->
                    new JLabel(value == null ? "" : value.getFullName() + (value.isActive() ? "" : " [INACTIVE]")));

                int res = Dialogs.confirmOkCancel(this, cbEmp, "Select Employee");
                if (res != JOptionPane.OK_OPTION) return;

                emp = (Employee) cbEmp.getSelectedItem();
                if (emp == null) { showError("Please select an employee."); return; }
            } else {
                emp = loggedInUser;
            }

            List<LeaveBalance> balances = leaveService.getBalanceByEmployee(emp.getId());

            String[] cols = {"Leave Type", "Total", "Used", "Available"};
            DefaultTableModel bModel = new DefaultTableModel(cols, 0);
            for (LeaveBalance b : balances) {
                bModel.addRow(new Object[]{
                    b.getLeaveType(), b.getTotalDays(),
                    b.getUsedDays(), b.getAvailableDays()
                });
            }
            JTable bTable = new JTable(bModel);
            bTable.setRowHeight(24);

            Dialogs.info(this,
                new JScrollPane(bTable),
                "Leave Balance: " + emp.getFullName());
        } catch (Exception ex) {
            showError("Error: " + ex.getMessage());
        }
    }

    private boolean isAdmin() {
        return "ADMIN".equalsIgnoreCase(loggedInUser.getSystemRole()) && !isInternRole();
    }

    private boolean isManager() {
        // Yalnizca kullanici MANAGER, HR veya ADMIN ise true doner (Intern degilse)
        String role = loggedInUser.getSystemRole();
        if (isInternRole()) return false;
        return "MANAGER".equalsIgnoreCase(role) || "HR".equalsIgnoreCase(role) || "ADMIN".equalsIgnoreCase(role);
    }

    private boolean isInternRole() {
        return "Intern".equalsIgnoreCase(loggedInUser.getRole().getTitle());
    }

    private boolean isManagerOrAdmin() {
        return isManager();
    }

    private boolean isFirstApprover(LeaveRequest req) {
        Employee effectiveManager = resolveEffectiveManager(req.getEmployee());
        return effectiveManager != null && effectiveManager.getId().equals(loggedInUser.getId());
    }

    private Employee resolveEffectiveManager(Employee employee) {
        if (employee == null) return null;
        if (employee.getManager() != null && employee.getManager().getId() != null) {
            return employee.getManager();
        }
        if (employee.getDepartment() != null
                && employee.getDepartment().getManager() != null
                && employee.getDepartment().getManager().getId() != null) {
            return employee.getDepartment().getManager();
        }
        return null;
    }

    private boolean isSecondApprover() {
        return ("HR".equalsIgnoreCase(loggedInUser.getSystemRole()) || isAdmin()) && !isInternRole();
    }

    private void showError(String msg) {
        Dialogs.error(this, msg);
    }
}
