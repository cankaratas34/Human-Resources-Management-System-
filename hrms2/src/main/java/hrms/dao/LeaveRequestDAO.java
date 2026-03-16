package hrms.dao;

import hrms.db.DbInit;
import hrms.domain.Employee;
import hrms.domain.LeaveRequest;
import hrms.singleton.AppLogger;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/**
 * LeaveRequestDAO.java
 * package: hrms.dao
 * Week 6: DAO Layer + JDBC
 *
 * Trigger: trg_after_leave_approve fires when status -> APPROVED
 *   -> leave_balances.used_days incremented automatically
 *   -> audit_logs entry written automatically
 */
public class LeaveRequestDAO {

    private final AppLogger   logger = AppLogger.getInstance();
    private final EmployeeDAO empDAO = new EmployeeDAO();

    // total_days is STORED — do NOT include in INSERT
    public void save(LeaveRequest req) throws SQLException {
        String sql = "INSERT INTO leave_requests "
                   + "(employee_id, leave_type, start_date, end_date, "
                   + " reason, status, approved_by) VALUES (?,?,?,?,?,?,?)";
        Connection conn = DbInit.getInstance().getConnection();
        PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
        ps.setLong(1,   req.getEmployee().getId());
        ps.setString(2, req.getLeaveType().toUpperCase());
        ps.setDate(3,   Date.valueOf(req.getStartDate()));
        ps.setDate(4,   Date.valueOf(req.getEndDate()));
        ps.setString(5, req.getReason());
        ps.setString(6, req.getStatus().toUpperCase());
        if (req.getApprovedBy() != null) ps.setLong(7, req.getApprovedBy().getId());
        else                             ps.setNull(7, Types.BIGINT);
        ps.executeUpdate();
        ResultSet rs = ps.getGeneratedKeys();
        if (rs.next()) req.setId(rs.getLong(1));
        rs.close(); ps.close();

        logger.logCreate(req.getEmployee().getId(), "leave_requests",
                req.getEmployee().getFullName() + " | " + req.getLeaveType()
                + " | " + req.getStartDate() + "-" + req.getEndDate());
    }

    // When status -> APPROVED: trigger fires automatically
    public void updateStatus(LeaveRequest req, Long actorId) throws SQLException {
        String sql = "UPDATE leave_requests SET status = ?, approved_by = ? WHERE id = ?";
        Connection conn = DbInit.getInstance().getConnection();
        PreparedStatement ps = conn.prepareStatement(sql);
        ps.setString(1, req.getStatus().toUpperCase());
        if (req.getApprovedBy() != null) ps.setLong(2, req.getApprovedBy().getId());
        else                             ps.setNull(2, Types.BIGINT);
        ps.setLong(3, req.getId());
        ps.executeUpdate(); ps.close();
        // If APPROVED: trigger handles leave_balances + audit_log automatically
    }

    public LeaveRequest findById(Long id) throws SQLException {
        String sql = "SELECT * FROM leave_requests WHERE id = ?";
        Connection conn = DbInit.getInstance().getConnection();
        PreparedStatement ps = conn.prepareStatement(sql);
        ps.setLong(1, id);
        ResultSet rs = ps.executeQuery();
        LeaveRequest req = rs.next() ? mapRow(rs) : null;
        rs.close(); ps.close();
        return req;
    }

    public List<LeaveRequest> findPending() throws SQLException {
        String sql = "SELECT * FROM leave_requests WHERE status = 'PENDING' "
                   + "ORDER BY created_at ASC";
        Connection conn = DbInit.getInstance().getConnection();
        Statement st = conn.createStatement();
        ResultSet rs = st.executeQuery(sql);
        List<LeaveRequest> list = new ArrayList<>();
        while (rs.next()) list.add(mapRow(rs));
        rs.close(); st.close();
        return list;
    }

    public List<LeaveRequest> findByEmployee(Long empId) throws SQLException {
        String sql = "SELECT * FROM leave_requests WHERE employee_id = ? "
                   + "ORDER BY created_at DESC";
        Connection conn = DbInit.getInstance().getConnection();
        PreparedStatement ps = conn.prepareStatement(sql);
        ps.setLong(1, empId);
        ResultSet rs = ps.executeQuery();
        List<LeaveRequest> list = new ArrayList<>();
        while (rs.next()) list.add(mapRow(rs));
        rs.close(); ps.close();
        return list;
    }

    private LeaveRequest mapRow(ResultSet rs) throws SQLException {
        LeaveRequest req = new LeaveRequest();
        req.setId(rs.getLong("id"));
        req.setLeaveType(rs.getString("leave_type"));
        req.setStartDate(rs.getDate("start_date").toLocalDate());
        req.setEndDate(rs.getDate("end_date").toLocalDate());
        req.setTotalDays(rs.getInt("total_days")); // STORED — read from DB
        req.setReason(rs.getString("reason"));
        req.setStatus(rs.getString("status"));
        req.setCreatedAt(rs.getTimestamp("created_at").toLocalDateTime());
        req.setEmployee(empDAO.findById(rs.getLong("employee_id")));
        long apprId = rs.getLong("approved_by");
        if (!rs.wasNull()) req.setApprovedBy(empDAO.findById(apprId));
        return req;
    }
}
