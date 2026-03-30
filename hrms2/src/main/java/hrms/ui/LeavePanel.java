package hrms.ui;

import hrms.domain.*;
import hrms.factory.LeaveRequestFactory;
import hrms.service.EmployeeService;
import hrms.service.LeaveService;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.time.LocalDate;
import java.util.List;
import java.util.stream.Collectors;

/**
 * LeavePanel.java
 * package: hrms.ui
 * Week 5: Swing  |  Week 4: Factory Pattern (LeaveRequestFactory)
 */
public class LeavePanel extends JPanel {

    private final LeaveService    leaveService = new LeaveService();
    private final EmployeeService empService   = new EmployeeService();
    private final Employee        loggedInUser;

    private JTable            requestTable;
    private DefaultTableModel requestModel;
    private JTable            balanceTable;
    private DefaultTableModel balanceModel;

    public LeavePanel(Employee loggedInUser) {
        this.loggedInUser = loggedInUser;
        setLayout(new BorderLayout(8, 8));
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        buildUI();
        loadPending();
    }

    private void buildUI() {
        // ── Top: Pending requests ─────────────────────────
        JPanel topPanel = new JPanel(new BorderLayout());
        topPanel.setBorder(BorderFactory.createTitledBorder("Pending Leave Requests"));

        String[] reqCols = {"ID", "Employee", "Type", "Start", "End", "Days", "Reason", "Status"};
        requestModel = new DefaultTableModel(reqCols, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        requestTable = new JTable(requestModel);
        requestTable.setRowHeight(24);
        requestTable.setFont(new Font("SansSerif", Font.PLAIN, 12));
        requestTable.getTableHeader().setFont(new Font("SansSerif", Font.BOLD, 12));

        JPanel reqToolbar = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 4));
        JButton btnRequest  = new JButton("➕  New Request");
        JButton btnApprove  = new JButton("✅  Approve");
        JButton btnReject   = new JButton("❌  Reject");
        JButton btnRefresh  = new JButton("🔄  Refresh");
        JButton btnBalance  = new JButton("📊  View Balance");

        btnRequest.addActionListener(e -> showRequestDialog());
        btnApprove.addActionListener(e -> approveSelected());
        btnReject.addActionListener(e -> rejectSelected());
        btnRefresh.addActionListener(e -> loadPending());
        btnBalance.addActionListener(e -> showBalanceDialog());

        reqToolbar.add(btnRequest);
        reqToolbar.add(btnApprove);
        reqToolbar.add(btnReject);
        reqToolbar.add(btnRefresh);
        reqToolbar.add(btnBalance);

        if (!loggedInUser.getSystemRole().equals("ADMIN")) {
            btnApprove.setEnabled(false);
            btnReject.setEnabled(false);
        }

        topPanel.add(reqToolbar, BorderLayout.NORTH);
        topPanel.add(new JScrollPane(requestTable), BorderLayout.CENTER);

        add(topPanel, BorderLayout.CENTER);
    }

    private void loadPending() {
        requestModel.setRowCount(0);
        try {
            List<LeaveRequest> requests = leaveService.getPendingRequests();
            if (!loggedInUser.getSystemRole().equals("ADMIN")) {
                requests = requests.stream()
                    .filter(r -> r.getEmployee().getId().equals(loggedInUser.getId()))
                    .collect(Collectors.toList());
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
            showError("Error loading requests: " + ex.getMessage());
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
            if (loggedInUser.getSystemRole().equals("ADMIN")) {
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

            int res = JOptionPane.showConfirmDialog(this, form,
                "New Leave Request", JOptionPane.OK_CANCEL_OPTION);
            if (res != JOptionPane.OK_OPTION) return;

            Employee emp = loggedInUser.getSystemRole().equals("ADMIN") ? (Employee) cbEmp.getSelectedItem() : loggedInUser;
            LeaveRequest req = LeaveRequestFactory.create(
                emp,
                cbType.getSelectedItem().toString(),
                LocalDate.parse(startField.getText().trim()),
                LocalDate.parse(endField.getText().trim()),
                reason.getText().trim());

            leaveService.submitRequest(req);
            JOptionPane.showMessageDialog(this,
                "Leave request submitted!\nID: " + req.getId()
                + "\nTotal days: " + req.getTotalDays() + " (DB STORED column)",
                "Success", JOptionPane.INFORMATION_MESSAGE);
            loadPending();

        } catch (Exception ex) {
            showError("Error: " + ex.getMessage());
        }
    }

    private void approveSelected() {
        int row = requestTable.getSelectedRow();
        if (row < 0) { showError("Select a request first."); return; }
        Long reqId = (Long) requestModel.getValueAt(row, 0);
        try {
            LeaveRequest req = new LeaveRequest();
            req.setId(reqId);
            req.setStatus("APPROVED");
            Employee approver = empService.findById(1L); // demo: admin approves
            req.setApprovedBy(approver);
            leaveService.approve(req, approver);
            JOptionPane.showMessageDialog(this,
                "Approved!\n[Trigger] Leave balance deducted automatically.\n[Trigger] Audit log written.");
            loadPending();
        } catch (Exception ex) {
            showError("Error: " + ex.getMessage());
        }
    }

    private void rejectSelected() {
        int row = requestTable.getSelectedRow();
        if (row < 0) { showError("Select a request first."); return; }
        Long reqId = (Long) requestModel.getValueAt(row, 0);
        try {
            LeaveRequest req = new LeaveRequest();
            req.setId(reqId);
            req.setStatus("REJECTED");
            Employee approver = empService.findById(1L);
            req.setApprovedBy(approver);
            leaveService.reject(req, approver);
            JOptionPane.showMessageDialog(this, "Rejected. Balance unchanged.");
            loadPending();
        } catch (Exception ex) {
            showError("Error: " + ex.getMessage());
        }
    }

    private void showBalanceDialog() {
        try {
            Employee emp;
            if (loggedInUser.getSystemRole().equals("ADMIN")) {
                List<Employee> employees = empService.getAllActive();
                JComboBox<Employee> cbEmp = new JComboBox<>(employees.toArray(new Employee[0]));
                cbEmp.setRenderer((list, value, idx, sel, focus) ->
                    new JLabel(value == null ? "" : value.getFullName()));

                int res = JOptionPane.showConfirmDialog(this, cbEmp,
                    "Select Employee", JOptionPane.OK_CANCEL_OPTION);
                if (res != JOptionPane.OK_OPTION) return;

                emp = (Employee) cbEmp.getSelectedItem();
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

            JOptionPane.showMessageDialog(this,
                new JScrollPane(bTable),
                "Leave Balance: " + emp.getFullName(),
                JOptionPane.PLAIN_MESSAGE);
        } catch (Exception ex) {
            showError("Error: " + ex.getMessage());
        }
    }

    private void showError(String msg) {
        JOptionPane.showMessageDialog(this, msg, "Error", JOptionPane.ERROR_MESSAGE);
    }
}
