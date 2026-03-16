package hrms.dao;

import hrms.db.DbInit;
import hrms.domain.Employee;
import hrms.domain.LeaveBalance;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/**
 * LeaveBalanceDAO.java
 * package: hrms.dao
 * Week 6: DAO Layer + JDBC
 *
 * Rows are created automatically by trg_after_employee_insert.
 * This DAO is mainly READ-ONLY.
 * available_days is a STORED column — never write it, only read it.
 */
public class LeaveBalanceDAO {

    private final EmployeeDAO empDAO = new EmployeeDAO();

    public List<LeaveBalance> findByEmployee(Long empId) throws SQLException {
        String sql = "SELECT * FROM leave_balances WHERE employee_id = ?";
        Connection conn = DbInit.getInstance().getConnection();
        PreparedStatement ps = conn.prepareStatement(sql);
        ps.setLong(1, empId);
        ResultSet rs = ps.executeQuery();
        List<LeaveBalance> list = new ArrayList<>();
        while (rs.next()) list.add(mapRow(rs));
        rs.close(); ps.close();
        return list;
    }

    public LeaveBalance findByEmployeeAndType(Long empId, String leaveType) throws SQLException {
        String sql = "SELECT * FROM leave_balances WHERE employee_id = ? AND leave_type = ?";
        Connection conn = DbInit.getInstance().getConnection();
        PreparedStatement ps = conn.prepareStatement(sql);
        ps.setLong(1, empId);
        ps.setString(2, leaveType.toUpperCase());
        ResultSet rs = ps.executeQuery();
        LeaveBalance b = rs.next() ? mapRow(rs) : null;
        rs.close(); ps.close();
        return b;
    }

    private LeaveBalance mapRow(ResultSet rs) throws SQLException {
        LeaveBalance b = new LeaveBalance();
        b.setId(rs.getLong("id"));
        b.setLeaveType(rs.getString("leave_type"));
        b.setTotalDays(rs.getInt("total_days"));
        b.setUsedDays(rs.getInt("used_days"));
        b.setAvailableDays(rs.getInt("available_days")); // STORED — read only
        b.setEmployee(empDAO.findById(rs.getLong("employee_id")));
        return b;
    }
}
