package hrms.ui;

import hrms.domain.*;
import hrms.service.EmployeeService;
import hrms.service.PerformanceService;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.List;


public class PerformancePanel extends JPanel {

    private final PerformanceService perfService = new PerformanceService();
    private final EmployeeService    empService  = new EmployeeService();
    private final Employee           loggedInUser;

    private JTable            table;
    private DefaultTableModel model;
    private JTable            hrQueueTable;
    private DefaultTableModel hrQueueModel;
    private JTabbedPane       tabs;
    private JTextField        periodField;

    public PerformancePanel(Employee loggedInUser) {
        this.loggedInUser = loggedInUser;
        setLayout(new BorderLayout(8, 8));
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        add(buildTabs(), BorderLayout.CENTER);
        loadData("2026-Q1");
        loadHrQueueData();
    }

    private JComponent buildTabs() {
        tabs = new JTabbedPane();
        tabs.addTab("Reviews", buildReviewsTab());
        if (hasHrApprovalPermission()) {
            tabs.addTab("HR Queue", buildHrQueueTab());
        }
        return tabs;
    }

    private JComponent buildReviewsTab() {
        JPanel panel = new JPanel(new BorderLayout(8, 8));
        panel.add(buildToolbar(), BorderLayout.NORTH);

        String[] cols = {"ID", "Employee", "Reviewer", "Period",
                         "Technical", "Soft Skills", "Overall Rating", "Status", "HR Action", "Date"};
        model = new DefaultTableModel(cols, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        table = new JTable(model);
        table.setRowHeight(24);
        table.setFont(new Font("SansSerif", Font.PLAIN, 12));
        table.getTableHeader().setFont(new Font("SansSerif", Font.BOLD, 12));
        panel.add(new JScrollPane(table), BorderLayout.CENTER);
        return panel;
    }

    private JComponent buildHrQueueTab() {
        JPanel panel = new JPanel(new BorderLayout(8, 8));

        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 4));
        JButton approveBtn = new JButton("Approve Selected");
        JButton editBtn = new JButton("Edit Selected");
        JButton refreshBtn = new JButton("Refresh Queue");

        approveBtn.addActionListener(e -> handleHrQueueApprove());
        editBtn.addActionListener(e -> handleHrQueueEdit());
        refreshBtn.addActionListener(e -> loadHrQueueData());

        top.add(approveBtn);
        top.add(editBtn);
        top.add(refreshBtn);
        panel.add(top, BorderLayout.NORTH);

        hrQueueModel = new DefaultTableModel(
                new Object[]{"ID", "Employee", "Reviewer", "Period", "Technical", "Soft", "Feedback"}, 0) {
            @Override public boolean isCellEditable(int row, int column) { return false; }
        };
        hrQueueTable = new JTable(hrQueueModel);
        hrQueueTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        hrQueueTable.setRowHeight(24);
        panel.add(new JScrollPane(hrQueueTable), BorderLayout.CENTER);
        return panel;
    }

    private JComponent buildToolbar() {
        JPanel toolbar = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 4));
        JButton btnAdd      = new JButton("➕  Add Review");
        JButton btnView     = new JButton("👁  View Details");
        JButton btnByEmp    = new JButton("👤  By Employee");
        JButton btnHrQueue  = new JButton("✅  HR Queue");
        periodField = new JTextField("2026-Q1", 8);
        JButton btnPeriod   = new JButton("📅  Load Period");

        btnAdd.addActionListener(e -> showAddDialog());
        btnView.addActionListener(e -> showDetailsDialog());
        btnByEmp.addActionListener(e -> showByEmployeeDialog());
        btnHrQueue.addActionListener(e -> openHrQueueTab());
        btnPeriod.addActionListener(e -> loadData(periodField.getText().trim()));

        toolbar.add(btnAdd);
        toolbar.add(btnView);
        toolbar.add(btnByEmp);
        toolbar.add(btnHrQueue);
        toolbar.add(new JLabel("  Period:"));
        toolbar.add(periodField);
        toolbar.add(btnPeriod);

        if (!canCreateReview()) {
            btnAdd.setEnabled(false);
        }
        if (!hasHrApprovalPermission()) {
            btnHrQueue.setEnabled(false);
        }

        return toolbar;
    }

    private void loadData(String period) {
        model.setRowCount(0);
        try {
            List<PerformanceReview> reviews = perfService.getVisibleByPeriod(loggedInUser, period);
            for (PerformanceReview r : reviews) {
                model.addRow(new Object[]{
                    r.getId(),
                    r.getEmployee().getFullName(),
                    r.getReviewer().getFullName(),
                    r.getReviewPeriod(),
                    r.getTechnicalScore(),
                    r.getSoftSkillsScore(),
                    r.getOverallRating(),   // STORED — DB tarafinda hesaplanir
                    r.getWorkflowStatus(),
                    r.getHrAction() == null ? "-" : r.getHrAction(),
                    r.getReviewDate()
                });
            }
        } catch (Exception ex) {
            Dialogs.error(this, "Error: " + ex.getMessage());
        }
    }

    private void showAddDialog() {
        try {
            List<Employee> employees = perfService.getReviewableEmployees(loggedInUser);
            if (employees.isEmpty()) {
                Dialogs.warn(this, "No eligible employees found for your role.");
                return;
            }

            JComboBox<Employee> cbEmp = new JComboBox<>(employees.toArray(new Employee[0]));
            for (JComboBox<Employee> cb : new JComboBox[]{cbEmp}) {
                cb.setRenderer((list, value, idx, sel, focus) ->
                    new JLabel(value == null ? "" : value.getFullName()));
            }

            JTextField tfPeriod   = new JTextField("2026-Q1", 10);
            JSpinner   spTech     = new JSpinner(new SpinnerNumberModel(3, 1, 5, 1));
            JSpinner   spSoft     = new JSpinner(new SpinnerNumberModel(3, 1, 5, 1));
            JTextField tfFeedback = new JTextField(25);

            JPanel form = new JPanel(new GridLayout(0, 2, 6, 6));
            form.add(new JLabel("Employee:")); form.add(cbEmp);
            form.add(new JLabel("Reviewer:")); form.add(new JLabel(loggedInUser.getFullName()));
            form.add(new JLabel("Period:"));   form.add(tfPeriod);
            form.add(new JLabel("Technical Score (1-5):")); form.add(spTech);
            form.add(new JLabel("Soft Skills Score (1-5):")); form.add(spSoft);
            form.add(new JLabel("Feedback:")); form.add(tfFeedback);

            int res = Dialogs.confirmOkCancel(this, form, "Add Performance Review — Builder Pattern");
            if (res != JOptionPane.OK_OPTION) return;

            Employee emp = (Employee) cbEmp.getSelectedItem();

            PerformanceReview review = perfService.submitReview(
                    loggedInUser,
                    emp,
                    tfPeriod.getText().trim(),
                    (Integer) spTech.getValue(),
                    (Integer) spSoft.getValue(),
                    tfFeedback.getText().trim());

            Dialogs.success(this,
                "Review saved!\nStatus: " + review.getWorkflowStatus()
                + "\nOverall Rating: " + review.getOverallRating());
            loadData(tfPeriod.getText().trim());
            loadHrQueueData();

        } catch (Exception ex) {
            Dialogs.error(this, "Error: " + ex.getMessage());
        }
    }


    private void showByEmployeeDialog() {
        try {
            Employee emp;
            String sysRole = loggedInUser.getSystemRole().toUpperCase();
            boolean isAdminOrHR = "ADMIN".equals(sysRole) || "HR".equals(sysRole);
            boolean isManager = "MANAGER".equals(sysRole);

            if (isAdminOrHR || isManager) {
                List<Employee> employees = empService.getAllForReportingSelection();
                JComboBox<Employee> cbEmp = new JComboBox<>(employees.toArray(new Employee[0]));
                cbEmp.setRenderer((list, value, idx, sel, focus) ->
                    new JLabel(value == null ? "" : value.getFullName() + (value.isActive() ? "" : " [INACTIVE]")));
                int res = Dialogs.confirmOkCancel(this, cbEmp, "Select Employee");
                if (res != JOptionPane.OK_OPTION) return;
                emp = (Employee) cbEmp.getSelectedItem();
            } else {
                emp = loggedInUser;
            }
            model.setRowCount(0);
            List<PerformanceReview> reviews = perfService.getVisibleByEmployee(loggedInUser, emp.getId());
            for (PerformanceReview r : reviews) {
                model.addRow(new Object[]{
                    r.getId(), r.getEmployee().getFullName(),
                    r.getReviewer().getFullName(), r.getReviewPeriod(),
                    r.getTechnicalScore(), r.getSoftSkillsScore(),
                    r.getOverallRating(), r.getWorkflowStatus(),
                    r.getHrAction() == null ? "-" : r.getHrAction(), r.getReviewDate()
                });
            }
            loadHrQueueData();
        } catch (Exception ex) {
            Dialogs.error(this, "Error: " + ex.getMessage());
        }
    }

    private void showDetailsDialog() {
        int row = table.getSelectedRow();
        if (row < 0) {
            Dialogs.warn(this, "Select a review to view details.");
            return;
        }

        try {
            Long id = (Long) model.getValueAt(row, 0);
            PerformanceReview review = perfService.getById(id);

            JPanel panel = new JPanel(new GridLayout(0, 2, 10, 10));
            panel.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));

            panel.add(new JLabel("ID:")); panel.add(new JLabel(String.valueOf(review.getId())));
            panel.add(new JLabel("Employee:")); panel.add(new JLabel(review.getEmployee().getFullName()));
            panel.add(new JLabel("Reviewer:")); panel.add(new JLabel(review.getReviewer().getFullName()));
            panel.add(new JLabel("Period:")); panel.add(new JLabel(review.getReviewPeriod()));
            panel.add(new JLabel("Technical Score:")); panel.add(new JLabel(String.valueOf(review.getTechnicalScore())));
            panel.add(new JLabel("Soft Skills Score:")); panel.add(new JLabel(String.valueOf(review.getSoftSkillsScore())));
            panel.add(new JLabel("Overall Rating:")); panel.add(new JLabel(String.valueOf(review.getOverallRating())));
            panel.add(new JLabel("Workflow Status:")); panel.add(new JLabel(review.getWorkflowStatus()));
            panel.add(new JLabel("HR Action:")); panel.add(new JLabel(review.getHrAction() == null ? "-" : review.getHrAction()));
            panel.add(new JLabel("Review Date:")); panel.add(new JLabel(review.getReviewDate().toString()));
            panel.add(new JLabel("Feedback:"));
            JTextArea taFeedback = new JTextArea(review.getFeedback(), 3, 20);
            taFeedback.setEditable(false);
            taFeedback.setLineWrap(true);
            taFeedback.setWrapStyleWord(true);
            panel.add(new JScrollPane(taFeedback));

            Dialogs.info(this, panel, "Performance Review Details");

        } catch (Exception ex) {
            Dialogs.error(this, "Error: " + ex.getMessage());
        }
    }

    private void loadHrQueueData() {
        if (!hasHrApprovalPermission() || hrQueueModel == null) {
            return;
        }
        hrQueueModel.setRowCount(0);
        try {
            List<PerformanceReview> pending = perfService.getPendingForHr(loggedInUser);
            for (PerformanceReview r : pending) {
                hrQueueModel.addRow(new Object[]{
                        r.getId(),
                        r.getEmployee().getFullName(),
                        r.getReviewer().getFullName(),
                        r.getReviewPeriod(),
                        r.getTechnicalScore(),
                        r.getSoftSkillsScore(),
                        r.getFeedback()
                });
            }
        } catch (Exception ex) {
            Dialogs.error(this, "Error: " + ex.getMessage());
        }
    }

    private void openHrQueueTab() {
        if (!hasHrApprovalPermission()) {
            Dialogs.warn(this, "Only HR/Admin can access the HR queue.");
            return;
        }
        loadHrQueueData();
        tabs.setSelectedIndex(Math.max(0, tabs.getTabCount() - 1));
    }

    private void handleHrQueueApprove() {
        Long reviewId = getSelectedHrQueueReviewId();
        if (reviewId == null) return;
        try {
            perfService.approvePendingReview(loggedInUser, reviewId);
            Dialogs.success(this, "Review approved and sent to employee.");
            loadHrQueueData();
            loadData(periodField.getText().trim());
        } catch (Exception ex) {
            Dialogs.error(this, "Approval failed: " + ex.getMessage());
        }
    }

    private void handleHrQueueEdit() {
        Long reviewId = getSelectedHrQueueReviewId();
        if (reviewId == null) return;
        showHrDecisionDialog(reviewId, true);
    }

    private Long getSelectedHrQueueReviewId() {
        if (hrQueueTable == null) {
            return null;
        }
        int row = hrQueueTable.getSelectedRow();
        if (row < 0) {
            Dialogs.warn(this, "Please select a review from the HR queue.");
            return null;
        }
        return ((Number) hrQueueModel.getValueAt(row, 0)).longValue();
    }

    private void showHrDecisionDialog(Long reviewId, boolean forceEdit) {
        if (!forceEdit) {
            String[] options = {"Approve", "Edit", "Cancel"};
            int choice = JOptionPane.showOptionDialog(this,
                    "Choose HR action for review #" + reviewId,
                    "HR Approval Decision",
                    JOptionPane.DEFAULT_OPTION,
                    JOptionPane.QUESTION_MESSAGE,
                    null,
                    options,
                    options[0]);

            if (choice == 0) {
                handleHrQueueApprove();
                return;
            }
            if (choice != 1) {
                return;
            }
        }

        try {
            PerformanceReview original = perfService.getById(reviewId);
            JSpinner spTech = new JSpinner(new SpinnerNumberModel(original.getTechnicalScore(), 1, 5, 1));
            JSpinner spSoft = new JSpinner(new SpinnerNumberModel(original.getSoftSkillsScore(), 1, 5, 1));
            JTextArea taFeedback = new JTextArea(original.getFeedback(), 5, 28);
            taFeedback.setLineWrap(true);
            taFeedback.setWrapStyleWord(true);

            JPanel form = new JPanel(new GridLayout(0, 2, 8, 8));
            form.add(new JLabel("Technical Score (1-5):"));
            form.add(spTech);
            form.add(new JLabel("Soft Skills Score (1-5):"));
            form.add(spSoft);
            form.add(new JLabel("Feedback:"));
            form.add(new JScrollPane(taFeedback));

            int confirm = Dialogs.confirmOkCancel(this, form, "Edit and Finalize Review");
            if (confirm != JOptionPane.OK_OPTION) return;

            perfService.editAndFinalizePendingReview(
                    loggedInUser,
                    reviewId,
                    (Integer) spTech.getValue(),
                    (Integer) spSoft.getValue(),
                    taFeedback.getText().trim());
            Dialogs.success(this, "Review edited by HR and finalized for employee.");
            loadHrQueueData();
            loadData(periodField.getText().trim());
        } catch (Exception ex) {
            Dialogs.error(this, "Edit failed: " + ex.getMessage());
        }
    }

    private boolean canCreateReview() {
        String sysRole = loggedInUser.getSystemRole();
        String roleTitle = loggedInUser.getRole().getTitle();

        // Sistem rolu HR olsa bile rol unvani Intern ise izin verme
        if ("Intern".equalsIgnoreCase(roleTitle)) {
            return false;
        }

        return "ADMIN".equalsIgnoreCase(sysRole)
                || "HR".equalsIgnoreCase(sysRole)
                || "MANAGER".equalsIgnoreCase(sysRole);
    }

    private boolean hasHrApprovalPermission() {
        String sysRole = loggedInUser.getSystemRole();
        return "ADMIN".equalsIgnoreCase(sysRole) || "HR".equalsIgnoreCase(sysRole);
    }
}
