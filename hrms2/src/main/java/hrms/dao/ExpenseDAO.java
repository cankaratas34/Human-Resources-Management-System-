package hrms.dao;

import hrms.db.DbInit;
import hrms.domain.Expense;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class ExpenseDAO {

    private final EmployeeDAO empDAO = new EmployeeDAO();

    // Sema scriptleri calismadiysa masraf modulu tablo/indexlerini hazirlar.
    private void ensureExpenseSchema() throws SQLException {
        String sql = "IF OBJECT_ID('dbo.expenses', 'U') IS NULL "
                + "BEGIN "
                + "CREATE TABLE dbo.expenses ("
                + "id BIGINT IDENTITY(1,1) PRIMARY KEY,"
                + "employee_id BIGINT NOT NULL,"
                + "description VARCHAR(500) NOT NULL,"
                + "amount DECIMAL(10,2) NOT NULL,"
                + "expense_date DATE NOT NULL,"
                + "category VARCHAR(50) NOT NULL CONSTRAINT DF_expenses_category DEFAULT 'OTHER',"
                + "status VARCHAR(20) NOT NULL CONSTRAINT DF_expenses_status DEFAULT 'PENDING',"
                + "approver_notes TEXT NULL,"
                + "created_at DATETIME2 NOT NULL CONSTRAINT DF_expenses_created_at DEFAULT SYSDATETIME(),"
                + "updated_at DATETIME2 NULL,"
                + "CONSTRAINT FK_expenses_employee FOREIGN KEY (employee_id) REFERENCES dbo.employees(id),"
                + "CONSTRAINT CK_expenses_category CHECK (category IN ('TRAVEL','MEAL','SUPPLIES','ACCOMMODATION','OTHER')) ,"
                + "CONSTRAINT CK_expenses_status CHECK (status IN ('PENDING','APPROVED','REJECTED','REIMBURSED')) ,"
                + "CONSTRAINT CK_expenses_amount CHECK (amount > 0)"
                + ") "
                + "END;"
                + "IF OBJECT_ID('dbo.expenses', 'U') IS NOT NULL "
                + "BEGIN "
                + "IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE name='IX_expenses_employee_status' AND object_id=OBJECT_ID('dbo.expenses')) "
                + "CREATE INDEX IX_expenses_employee_status ON dbo.expenses(employee_id, status, expense_date DESC);"
                + "IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE name='IX_expenses_status_date' AND object_id=OBJECT_ID('dbo.expenses')) "
                + "CREATE INDEX IX_expenses_status_date ON dbo.expenses(status, expense_date DESC);"
                + "END;";

        Connection conn = DbInit.getInstance().getConnection();
        PreparedStatement ps = conn.prepareStatement(sql);
        ps.execute();
        ps.close();
    }

    public void save(Expense expense) throws SQLException {
        ensureExpenseSchema();
        String sql = "INSERT INTO dbo.expenses "
                   + "(employee_id, description, amount, expense_date, category, status, approver_notes) "
                   + "VALUES (?,?,?,?,?,?,?)";
        Connection conn = DbInit.getInstance().getConnection();
        PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
        ps.setLong(1, expense.getEmployee().getId());
        ps.setString(2, expense.getDescription());
        ps.setDouble(3, expense.getAmount());
        ps.setDate(4, Date.valueOf(expense.getExpenseDate()));
        ps.setString(5, expense.getCategory().toUpperCase());
        ps.setString(6, expense.getStatus().toUpperCase());
        ps.setString(7, expense.getApproverNotes());
        ps.executeUpdate();
        ResultSet rs = ps.getGeneratedKeys();
        if (rs.next()) expense.setId(rs.getLong(1));
        rs.close();
        ps.close();
    }

    public void update(Expense expense) throws SQLException {
        ensureExpenseSchema();
        String sql = "UPDATE dbo.expenses SET status = ?, approver_notes = ? WHERE id = ?";
        Connection conn = DbInit.getInstance().getConnection();
        PreparedStatement ps = conn.prepareStatement(sql);
        ps.setString(1, expense.getStatus().toUpperCase());
        ps.setString(2, expense.getApproverNotes());
        ps.setLong(3, expense.getId());
        ps.executeUpdate();
        ps.close();
    }

    public Expense findById(Long id) throws SQLException {
        ensureExpenseSchema();
        String sql = "SELECT * FROM dbo.expenses WHERE id = ?";
        Connection conn = DbInit.getInstance().getConnection();
        PreparedStatement ps = conn.prepareStatement(sql);
        ps.setLong(1, id);
        ResultSet rs = ps.executeQuery();
        Expense expense = rs.next() ? mapRow(rs) : null;
        rs.close();
        ps.close();
        return expense;
    }

    public List<Expense> findByEmployee(Long empId) throws SQLException {
        ensureExpenseSchema();
        String sql = "SELECT * FROM dbo.expenses WHERE employee_id = ? ORDER BY expense_date DESC";
        Connection conn = DbInit.getInstance().getConnection();
        PreparedStatement ps = conn.prepareStatement(sql);
        ps.setLong(1, empId);
        ResultSet rs = ps.executeQuery();
        List<Expense> list = new ArrayList<>();
        while (rs.next()) list.add(mapRow(rs));
        rs.close();
        ps.close();
        return list;
    }

    public List<Expense> findByStatus(String status) throws SQLException {
        ensureExpenseSchema();
        String sql = "SELECT * FROM dbo.expenses WHERE status = ? ORDER BY expense_date DESC";
        Connection conn = DbInit.getInstance().getConnection();
        PreparedStatement ps = conn.prepareStatement(sql);
        ps.setString(1, status.toUpperCase());
        ResultSet rs = ps.executeQuery();
        List<Expense> list = new ArrayList<>();
        while (rs.next()) list.add(mapRow(rs));
        rs.close();
        ps.close();
        return list;
    }

    public List<Expense> findPending() throws SQLException {
        return findByStatus("PENDING");
    }

    public List<Expense> findAll() throws SQLException {
        ensureExpenseSchema();
        String sql = "SELECT * FROM dbo.expenses ORDER BY expense_date DESC, created_at DESC";
        Connection conn = DbInit.getInstance().getConnection();
        PreparedStatement ps = conn.prepareStatement(sql);
        ResultSet rs = ps.executeQuery();
        List<Expense> list = new ArrayList<>();
        while (rs.next()) list.add(mapRow(rs));
        rs.close();
        ps.close();
        return list;
    }

    private Expense mapRow(ResultSet rs) throws SQLException {
        Expense expense = new Expense();
        expense.setId(rs.getLong("id"));
        expense.setEmployee(empDAO.findById(rs.getLong("employee_id")));
        expense.setDescription(rs.getString("description"));
        expense.setAmount(rs.getDouble("amount"));
        expense.setExpenseDate(rs.getDate("expense_date").toLocalDate());
        expense.setCategory(rs.getString("category"));
        expense.setStatus(rs.getString("status"));
        expense.setApproverNotes(rs.getString("approver_notes"));
        Timestamp createdAt = rs.getTimestamp("created_at");
        if (createdAt != null) expense.setCreatedAt(createdAt.toLocalDateTime());
        Timestamp updatedAt = rs.getTimestamp("updated_at");
        if (updatedAt != null) expense.setUpdatedAt(updatedAt.toLocalDateTime());
        return expense;
    }
}
