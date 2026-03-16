package hrms.service;

import hrms.dao.LeaveBalanceDAO;
import hrms.dao.LeaveRequestDAO;
import hrms.domain.Employee;
import hrms.domain.LeaveBalance;
import hrms.domain.LeaveRequest;
import hrms.singleton.AppLogger;

import java.sql.SQLException;
import java.util.List;

/**
 * LeaveService.java
 * package: hrms.service
 * Week 6: Service Layer
 */
public class LeaveService {

    private final LeaveRequestDAO leaveDAO   = new LeaveRequestDAO();
    private final LeaveBalanceDAO balanceDAO = new LeaveBalanceDAO();
    private final AppLogger       logger     = AppLogger.getInstance();

    public void submitRequest(LeaveRequest req) throws SQLException {
        // Check available balance before saving
        LeaveBalance balance = balanceDAO.findByEmployeeAndType(
                req.getEmployee().getId(), req.getLeaveType());
        if (balance != null && balance.getAvailableDays() < req.getTotalDays())
            throw new IllegalStateException(
                "Insufficient balance. Available: " + balance.getAvailableDays()
                + " days. Requested: " + req.getTotalDays() + " days.");
        leaveDAO.save(req);
    }

    public void approve(LeaveRequest req, Employee approver) throws SQLException {
        req.setStatus("APPROVED");
        req.setApprovedBy(approver);
        leaveDAO.updateStatus(req, approver.getId());
        // trg_after_leave_approve fires:
        //   -> leave_balances.used_days incremented automatically
        //   -> audit_logs entry written automatically
    }

    public void reject(LeaveRequest req, Employee approver) throws SQLException {
        req.setStatus("REJECTED");
        req.setApprovedBy(approver);
        leaveDAO.updateStatus(req, approver.getId());
        // Trigger IF condition: OLD='PENDING' AND NEW='APPROVED' -> FALSE
        // Balance unchanged
    }

    public void cancel(LeaveRequest req) throws SQLException {
        req.setStatus("CANCELLED");
        leaveDAO.updateStatus(req, req.getEmployee().getId());
    }

    public List<LeaveRequest> getPendingRequests() throws SQLException {
        return leaveDAO.findPending();
    }

    public List<LeaveRequest> getByEmployee(Long empId) throws SQLException {
        return leaveDAO.findByEmployee(empId);
    }

    public List<LeaveBalance> getBalanceByEmployee(Long empId) throws SQLException {
        return balanceDAO.findByEmployee(empId);
    }

    public LeaveBalance getBalanceByType(Long empId, String type) throws SQLException {
        return balanceDAO.findByEmployeeAndType(empId, type);
    }
}
