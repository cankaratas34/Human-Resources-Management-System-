package hrms.service;

import hrms.dao.ExpenseDAO;
import hrms.dao.LeaveApprovalWorkflowDAO;
import hrms.dao.ManagerNotificationDAO;
import hrms.domain.Employee;
import hrms.domain.Expense;
import hrms.domain.LeaveApprovalWorkflow;
import hrms.domain.ManagerNotification;

import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;


public class ExpenseService {

    private final ExpenseDAO expenseDAO = new ExpenseDAO();
    private final LeaveApprovalWorkflowDAO approvalDAO = new LeaveApprovalWorkflowDAO();
    private final ManagerNotificationDAO notificationDAO = new ManagerNotificationDAO();

    public void submitExpense(Expense expense) throws SQLException {
        if (expense.getDescription() == null || expense.getDescription().trim().isEmpty()) {
            throw new IllegalArgumentException("Expense description is required.");
        }
        if (expense.getAmount() <= 0) {
            throw new IllegalArgumentException("Expense amount must be greater than 0.");
        }
        if (expense.getCategory() == null || expense.getCategory().trim().isEmpty()) {
            throw new IllegalArgumentException("Expense category is required.");
        }

        expense.setStatus("PENDING");
        expenseDAO.save(expense);

        // Departman yoneticisi icin bildirim olustur
        sendManagerNotification(expense, "EXPENSE_SUBMITTED");
    }

    public void approveExpense(Long expenseId, Employee approver, String notes) throws SQLException {
        Expense expense = expenseDAO.findById(expenseId);
        if (expense == null) {
            throw new IllegalArgumentException("Expense not found.");
        }

        expense.setStatus("APPROVED");
        expense.setApproverNotes(notes);
        expense.setUpdatedAt(LocalDateTime.now());
        expenseDAO.update(expense);

        // Calisan icin bildirim olustur
        sendEmployeeNotification(expense, "EXPENSE_APPROVED");
    }

    public void rejectExpense(Long expenseId, Employee approver, String notes) throws SQLException {
        Expense expense = expenseDAO.findById(expenseId);
        if (expense == null) {
            throw new IllegalArgumentException("Expense not found.");
        }

        expense.setStatus("REJECTED");
        expense.setApproverNotes(notes);
        expense.setUpdatedAt(LocalDateTime.now());
        expenseDAO.update(expense);

        // Calisan icin bildirim olustur
        sendEmployeeNotification(expense, "EXPENSE_REJECTED");
    }

    public void markAsReimbursed(Long expenseId) throws SQLException {
        Expense expense = expenseDAO.findById(expenseId);
        if (expense == null) {
            throw new IllegalArgumentException("Expense not found.");
        }
        if (!"APPROVED".equalsIgnoreCase(expense.getStatus())) {
            throw new IllegalStateException("Only approved expenses can be reimbursed.");
        }

        expense.setStatus("REIMBURSED");
        expense.setUpdatedAt(LocalDateTime.now());
        expenseDAO.update(expense);

        // Calisan icin bildirim olustur
        sendEmployeeNotification(expense, "EXPENSE_REIMBURSED");
    }

    public Expense getExpenseById(Long expenseId) throws SQLException {
        return expenseDAO.findById(expenseId);
    }

    public List<Expense> getEmployeeExpenses(Long employeeId) throws SQLException {
        return expenseDAO.findByEmployee(employeeId);
    }

    public List<Expense> getPendingExpenses() throws SQLException {
        return expenseDAO.findPending();
    }

    public List<Expense> getExpensesByStatus(String status) throws SQLException {
        return expenseDAO.findByStatus(status);
    }

    public List<Expense> getAllExpenses() throws SQLException {
        return expenseDAO.findAll();
    }

    public double getTotalExpenseAmount(List<Expense> expenses) {
        return expenses.stream().mapToDouble(Expense::getAmount).sum();
    }

    private void sendManagerNotification(Expense expense, String type) throws SQLException {
        // Calisanin yoneticisini bul
        Employee manager = expense.getEmployee().getManager();
        if (manager != null) {
            // Genel bir bildirim yapisi olmadigi icin mevcut sistemi kullanacagiz
            // Bu bir gecici cozumdur - production ortaminda yeni bir Notification domain'i olusturulabilir
        }
    }

    private void sendEmployeeNotification(Expense expense, String type) throws SQLException {
        // Masraf girisini yapan calisana bildirim gonder
        // Bu kisim mevcut bildirim sistemiyle entegre edilebilir
    }
}


