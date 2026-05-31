package hrms.ui;

import hrms.domain.Employee;
import hrms.domain.Expense;
import hrms.service.ExpenseService;
import hrms.service.EmployeeService;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;


public class ExpensePanel extends JPanel {

    private final Employee loggedInUser;
    private final ExpenseService expenseService = new ExpenseService();
    private final EmployeeService employeeService = new EmployeeService();

    private final DefaultTableModel expenseModel;
    private final JTable expenseTable;
    private List<Expense> currentExpenses = new ArrayList<>();

    public ExpensePanel(Employee loggedInUser) {
        this.loggedInUser = loggedInUser;
        setLayout(new BorderLayout(10, 10));
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        expenseModel = new DefaultTableModel(
                new Object[]{"ID", "Employee", "Description", "Amount", "Date", "Category", "Status", "Notes"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        expenseTable = new JTable(expenseModel);

        add(buildHeader(), BorderLayout.NORTH);
        add(buildMainPanel(), BorderLayout.CENTER);

        refreshData();
    }

    private JComponent buildHeader() {
        JPanel panel = new JPanel(new BorderLayout());
        JLabel title = new JLabel("Expense Management");
        title.setFont(new Font("SansSerif", Font.BOLD, 18));
        panel.add(title, BorderLayout.WEST);

        JLabel subtitle = new JLabel("Logged in as: " + loggedInUser.getFullName() + " (" + loggedInUser.getSystemRole() + ")");
        subtitle.setForeground(new Color(70, 70, 70));
        panel.add(subtitle, BorderLayout.EAST);
        return panel;
    }

    private JComponent buildMainPanel() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT));
        JButton submitBtn = new JButton("Submit Expense");
        JButton approveBtn = new JButton("Approve");
        JButton rejectBtn = new JButton("Reject");
        JButton reimburseBtn = new JButton("Mark as Reimbursed");
        JButton refreshBtn = new JButton("Refresh");
        JButton exportBtn = new JButton("📥 Export Report");

        submitBtn.addActionListener(e -> showSubmitExpenseDialog());
        approveBtn.addActionListener(e -> approveSelectedExpense());
        rejectBtn.addActionListener(e -> rejectSelectedExpense());
        reimburseBtn.addActionListener(e -> reimburseSelectedExpense());
        refreshBtn.addActionListener(e -> refreshData());
        exportBtn.addActionListener(e -> exportExpenseReport());

        // Yonetici olmayanlar icin onay butonlarini devre disi birak
        boolean canApprove = canApproveExpenses();
        approveBtn.setEnabled(canApprove);
        rejectBtn.setEnabled(canApprove);
        reimburseBtn.setEnabled(canApprove);

        actions.add(submitBtn);
        if (canApprove) {
            actions.add(approveBtn);
            actions.add(rejectBtn);
            actions.add(reimburseBtn);
        }
        actions.add(refreshBtn);
        actions.add(exportBtn);

        panel.add(actions, BorderLayout.NORTH);
        panel.add(new JScrollPane(expenseTable), BorderLayout.CENTER);
        return panel;
    }

    private void showSubmitExpenseDialog() {
        JTextField descField = new JTextField(30);
        JSpinner amountSpinner = new JSpinner(new SpinnerNumberModel(0.0, 0.0, 1000000.0, 1.0));
        JTextField dateField = new JTextField(LocalDate.now().toString(), 12);
        String[] categories = {"TRAVEL", "MEAL", "SUPPLIES", "ACCOMMODATION", "OTHER"};
        JComboBox<String> categoryBox = new JComboBox<>(categories);

        JPanel form = new JPanel(new GridLayout(0, 2, 8, 8));
        form.add(new JLabel("Description:"));
        form.add(descField);
        form.add(new JLabel("Amount (₺):"));
        form.add(amountSpinner);
        form.add(new JLabel("Date (YYYY-MM-DD):"));
        form.add(dateField);
        form.add(new JLabel("Category:"));
        form.add(categoryBox);

        int result = Dialogs.confirmOkCancel(this, form, "Submit Expense");
        if (result != JOptionPane.OK_OPTION) return;

        try {
            Expense expense = new Expense(
                    loggedInUser,
                    descField.getText().trim(),
                    ((Number) amountSpinner.getValue()).doubleValue(),
                    LocalDate.parse(dateField.getText().trim()),
                    (String) categoryBox.getSelectedItem()
            );
            expenseService.submitExpense(expense);
            refreshData();
            Dialogs.success(this, "Expense submitted successfully. Amount: ₺" +
                    String.format("%.2f", expense.getAmount()));
        } catch (Exception ex) {
            Dialogs.error(this, "Failed to submit expense: " + ex.getMessage());
        }
    }

    private void approveSelectedExpense() {
        int row = expenseTable.getSelectedRow();
        if (row < 0 || row >= currentExpenses.size()) {
            Dialogs.warn(this, "Please select an expense first.");
            return;
        }

        Expense expense = currentExpenses.get(row);
        JTextArea notesArea = new JTextArea(4, 40);
        notesArea.setLineWrap(true);
        notesArea.setWrapStyleWord(true);

        int result = Dialogs.confirmOkCancel(this, new JScrollPane(notesArea), "Approval Notes (optional)");
        if (result != JOptionPane.OK_OPTION) return;

        try {
            expenseService.approveExpense(expense.getId(), loggedInUser, notesArea.getText().trim());
            refreshData();
            Dialogs.success(this, "Expense approved. Employee will be notified.");
        } catch (Exception ex) {
            Dialogs.error(this, "Approval failed: " + ex.getMessage());
        }
    }

    private void rejectSelectedExpense() {
        int row = expenseTable.getSelectedRow();
        if (row < 0 || row >= currentExpenses.size()) {
            Dialogs.warn(this, "Please select an expense first.");
            return;
        }

        Expense expense = currentExpenses.get(row);
        JTextArea reasonArea = new JTextArea(4, 40);
        reasonArea.setLineWrap(true);
        reasonArea.setWrapStyleWord(true);

        int result = Dialogs.confirmOkCancel(this, new JScrollPane(reasonArea), "Rejection Reason");
        if (result != JOptionPane.OK_OPTION) return;

        try {
            if (reasonArea.getText().trim().isEmpty()) {
                Dialogs.warn(this, "Please provide a rejection reason.");
                return;
            }
            expenseService.rejectExpense(expense.getId(), loggedInUser, reasonArea.getText().trim());
            refreshData();
            Dialogs.success(this, "Expense rejected. Employee will be notified.");
        } catch (Exception ex) {
            Dialogs.error(this, "Rejection failed: " + ex.getMessage());
        }
    }

    private void reimburseSelectedExpense() {
        int row = expenseTable.getSelectedRow();
        if (row < 0 || row >= currentExpenses.size()) {
            Dialogs.warn(this, "Please select an expense first.");
            return;
        }

        Expense expense = currentExpenses.get(row);
        int confirm = JOptionPane.showConfirmDialog(this,
                "Mark expense as reimbursed?\n\nEmployee: " + expense.getEmployee().getFullName()
                + "\nAmount: ₺" + String.format("%.2f", expense.getAmount()),
                "Confirm Reimbursement", JOptionPane.YES_NO_OPTION);
        if (confirm != JOptionPane.YES_OPTION) return;

        try {
            expenseService.markAsReimbursed(expense.getId());
            refreshData();
            Dialogs.success(this, "Expense marked as reimbursed.");
        } catch (Exception ex) {
            Dialogs.error(this, "Failed to mark as reimbursed: " + ex.getMessage());
        }
    }

    private void exportExpenseReport() {
        try {
            JFileChooser fileChooser = new JFileChooser();
            fileChooser.setSelectedFile(new java.io.File("expense_report.csv"));
            fileChooser.setFileFilter(new javax.swing.filechooser.FileNameExtensionFilter("CSV Files (*.csv)", "csv"));

            int result = fileChooser.showSaveDialog(this);
            if (result != JFileChooser.APPROVE_OPTION) return;

            java.io.File file = fileChooser.getSelectedFile();
            exportToCSV(file);
            Dialogs.success(this, "Expense report exported successfully to:\n" + file.getAbsolutePath());
        } catch (Exception ex) {
            Dialogs.error(this, "Export failed: " + ex.getMessage());
        }
    }

    private void exportToCSV(java.io.File file) throws Exception {
        StringBuilder csv = new StringBuilder();
        csv.append("ID,Employee,Description,Amount,Date,Category,Status,Notes\n");

        for (Expense expense : currentExpenses) {
            csv.append(expense.getId()).append(",");
            csv.append("\"").append(expense.getEmployee().getFullName()).append("\",");
            csv.append("\"").append(expense.getDescription()).append("\",");
            csv.append(String.format("%.2f", expense.getAmount())).append(",");
            csv.append(expense.getExpenseDate()).append(",");
            csv.append(expense.getCategory()).append(",");
            csv.append(expense.getStatus()).append(",");
            csv.append("\"").append(expense.getApproverNotes() != null ? expense.getApproverNotes() : "").append("\"\n");
        }

        java.nio.file.Files.write(file.toPath(), csv.toString().getBytes());
    }

    private void refreshData() {
        expenseModel.setRowCount(0);
        try {
            currentExpenses = canApproveExpenses()
                    ? expenseService.getAllExpenses()
                    : expenseService.getEmployeeExpenses(loggedInUser.getId());

            for (Expense expense : currentExpenses) {
                expenseModel.addRow(new Object[]{
                        expense.getId(),
                        expense.getEmployee().getFullName(),
                        expense.getDescription(),
                        String.format("₺%.2f", expense.getAmount()),
                        expense.getExpenseDate(),
                        expense.getCategory(),
                        expense.getStatus(),
                        expense.getApproverNotes() != null ? expense.getApproverNotes() : ""
                });
            }
        } catch (Exception ex) {
            Dialogs.error(this, "Data could not be loaded: " + ex.getMessage());
        }
    }

    private boolean canApproveExpenses() {
        // Rol unvani Intern ise hicbir islem yapamasin
        if ("Intern".equalsIgnoreCase(loggedInUser.getRole().getTitle())) {
            return false;
        }
        String role = loggedInUser.getSystemRole();
        return "ADMIN".equalsIgnoreCase(role) || "HR".equalsIgnoreCase(role) || "MANAGER".equalsIgnoreCase(role);
    }
}


