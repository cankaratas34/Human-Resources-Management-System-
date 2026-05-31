package hrms.dao;

import hrms.db.DbInit;
import hrms.domain.Employee;
import hrms.domain.LeaveApprovalWorkflow;
import hrms.domain.LeaveRequest;
import hrms.singleton.AppLogger;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class LeaveApprovalWorkflowDAO {

    private final AppLogger logger = AppLogger.getInstance();
    private final EmployeeDAO empDAO = new EmployeeDAO();
    private final LeaveRequestDAO leaveDAO = new LeaveRequestDAO();

    // Bir onay aksiyonunu kaydet
    public void recordApproval(LeaveApprovalWorkflow workflow) throws SQLException {
        String sql = "INSERT INTO leave_approval_workflow "
                   + "(leave_request_id, approver_id, approval_level, action, reason) "
                   + "VALUES (?,?,?,?,?)";
        Connection conn = DbInit.getInstance().getConnection();
        PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
        ps.setLong(1, workflow.getLeaveRequest().getId());
        ps.setLong(2, workflow.getApprover().getId());
        ps.setInt(3, workflow.getApprovalLevel());
        ps.setString(4, workflow.getAction().toUpperCase());
        ps.setString(5, workflow.getReason());
        ps.executeUpdate();
        ResultSet rs = ps.getGeneratedKeys();
        if (rs.next()) workflow.setId(rs.getLong(1));
        rs.close(); ps.close();

        logger.logCreate(workflow.getApprover().getId(), "leave_approval_workflow",
                "Level " + workflow.getApprovalLevel() + ": " + workflow.getAction());
    }

    // Bir izin talebi icin is akisi gecmisini getir
    public List<LeaveApprovalWorkflow> getWorkflowHistory(Long leaveRequestId) throws SQLException {
        String sql = "SELECT * FROM leave_approval_workflow WHERE leave_request_id = ? ORDER BY created_at ASC";
        Connection conn = DbInit.getInstance().getConnection();
        PreparedStatement ps = conn.prepareStatement(sql);
        ps.setLong(1, leaveRequestId);
        ResultSet rs = ps.executeQuery();
        List<LeaveApprovalWorkflow> list = new ArrayList<>();
        while (rs.next()) list.add(mapRow(rs));
        rs.close(); ps.close();
        return list;
    }

    // Belirli seviyede, belirli onaylayici icin bekleyen onaylari getir
    public List<LeaveApprovalWorkflow> getPendingByApprover(Long approverId, int approvalLevel) throws SQLException {
        String sql = "SELECT DISTINCT law.* FROM leave_approval_workflow law "
                   + "WHERE law.approver_id = ? AND law.approval_level = ? "
                   + "ORDER BY law.created_at DESC";
        Connection conn = DbInit.getInstance().getConnection();
        PreparedStatement ps = conn.prepareStatement(sql);
        ps.setLong(1, approverId);
        ps.setInt(2, approvalLevel);
        ResultSet rs = ps.executeQuery();
        List<LeaveApprovalWorkflow> list = new ArrayList<>();
        while (rs.next()) list.add(mapRow(rs));
        rs.close(); ps.close();
        return list;
    }

    public LeaveApprovalWorkflow findById(Long id) throws SQLException {
        String sql = "SELECT * FROM leave_approval_workflow WHERE id = ?";
        Connection conn = DbInit.getInstance().getConnection();
        PreparedStatement ps = conn.prepareStatement(sql);
        ps.setLong(1, id);
        ResultSet rs = ps.executeQuery();
        LeaveApprovalWorkflow workflow = rs.next() ? mapRow(rs) : null;
        rs.close(); ps.close();
        return workflow;
    }

    private LeaveApprovalWorkflow mapRow(ResultSet rs) throws SQLException {
        LeaveApprovalWorkflow workflow = new LeaveApprovalWorkflow();
        workflow.setId(rs.getLong("id"));
        workflow.setLeaveRequest(leaveDAO.findById(rs.getLong("leave_request_id")));
        workflow.setApprover(empDAO.findById(rs.getLong("approver_id")));
        workflow.setApprovalLevel(rs.getInt("approval_level"));
        workflow.setAction(rs.getString("action"));
        workflow.setReason(rs.getString("reason"));
        workflow.setCreatedAt(rs.getTimestamp("created_at").toLocalDateTime());
        return workflow;
    }
}

