package hrms.dao;

import hrms.db.DbInit;
import hrms.domain.Allowance;
import hrms.domain.Employee;
import hrms.singleton.AppLogger;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/**
 * AllowanceDAO.java
 * package: hrms.dao
 */
public class AllowanceDAO {

    private final AppLogger   logger = AppLogger.getInstance();
    private final EmployeeDAO empDAO = new EmployeeDAO();

    public void save(Allowance a) throws SQLException {
        String sql = "INSERT INTO allowances (employee_id, allowance_type, amount, issue_date) "
                   + "VALUES (?,?,?,?)";
        Connection conn = DbInit.getInstance().getConnection();
        PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
        ps.setLong(1,       a.getEmployee().getId());
        ps.setString(2,     a.getAllowanceType());
        ps.setBigDecimal(3, a.getAmount());
        ps.setDate(4,       Date.valueOf(a.getIssueDate()));
        ps.executeUpdate();
        ResultSet rs = ps.getGeneratedKeys();
        if (rs.next()) a.setId(rs.getLong(1));
        rs.close(); ps.close();
        logger.logCreate(null, "allowances",
                a.getEmployee().getFullName() + " | " + a.getAllowanceType());
    }

    public List<Allowance> findByEmployee(Long empId) throws SQLException {
        String sql = "SELECT * FROM allowances WHERE employee_id = ? ORDER BY issue_date DESC";
        Connection conn = DbInit.getInstance().getConnection();
        PreparedStatement ps = conn.prepareStatement(sql);
        ps.setLong(1, empId);
        ResultSet rs = ps.executeQuery();
        List<Allowance> list = new ArrayList<>();
        while (rs.next()) list.add(mapRow(rs));
        rs.close(); ps.close();
        return list;
    }

    private Allowance mapRow(ResultSet rs) throws SQLException {
        Employee emp = empDAO.findById(rs.getLong("employee_id"));
        Allowance a = new Allowance(emp, rs.getString("allowance_type"),
                rs.getBigDecimal("amount"), rs.getDate("issue_date").toLocalDate());
        a.setId(rs.getLong("id"));
        return a;
    }
}
