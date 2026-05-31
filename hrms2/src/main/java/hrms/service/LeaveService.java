package hrms.service;

import hrms.dao.LeaveBalanceDAO;
import hrms.dao.LeaveRequestDAO;
import hrms.dao.LeaveApprovalWorkflowDAO;
import hrms.dao.ManagerNotificationDAO;
import hrms.domain.Employee;
import hrms.domain.LeaveBalance;
import hrms.domain.LeaveRequest;
import hrms.domain.LeaveApprovalWorkflow;
import hrms.domain.ManagerNotification;
import hrms.singleton.AppLogger;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;


public class LeaveService {

    private final LeaveRequestDAO leaveDAO              = new LeaveRequestDAO();
    private final LeaveBalanceDAO balanceDAO            = new LeaveBalanceDAO();
    private final LeaveApprovalWorkflowDAO workflowDAO  = new LeaveApprovalWorkflowDAO();
    private final ManagerNotificationDAO notificationDAO = new ManagerNotificationDAO();
    private final EmployeeService empService           = new EmployeeService();
    private final AppLogger       logger                = AppLogger.getInstance();

    public void submitRequest(LeaveRequest req) throws SQLException {
        // Kaydetmeden once kullanilabilir bakiyeyi kontrol et
        LeaveBalance balance = balanceDAO.findByEmployeeAndType(
                req.getEmployee().getId(), req.getLeaveType());
        if (balance != null && balance.getAvailableDays() < req.getTotalDays())
            throw new IllegalStateException(
                "Insufficient balance. Available: " + balance.getAvailableDays()
                + " days. Requested: " + req.getTotalDays() + " days.");
        leaveDAO.save(req);

        // Java tarafinda bildirim ekleme (DB trigger calismazsa yedek yol)
        try {
            Employee manager = resolveEffectiveManager(req.getEmployee());
            if (manager != null && manager.getId() != null) {
                List<ManagerNotification> existing =
                    notificationDAO.getAllByManager(manager.getId());
                boolean alreadyExists = existing.stream()
                    .anyMatch(n -> n.getLeaveRequest() != null
                                && req.getId() != null
                                && n.getLeaveRequest().getId() != null
                                && n.getLeaveRequest().getId().equals(req.getId()));
                if (!alreadyExists) {
                    ManagerNotification notif = new ManagerNotification();
                    notif.setManager(manager);
                    notif.setLeaveRequest(req);
                    notif.setNotificationType("NEW_REQUEST");
                    notif.setRead(false);
                    notificationDAO.createNotification(notif);
                    logger.logCreate(req.getEmployee().getId(), "manager_notification",
                        "Notification sent to manager " + manager.getId()
                        + " for leave request " + req.getId());
                }
            } else {
                System.err.println("[LeaveService] Warning: Employee "
                    + req.getEmployee().getId()
                    + " has no direct manager or department manager assigned — notification not sent.");
            }
        } catch (Exception e) {
            System.err.println("[LeaveService] Warning: Could not create notification: " + e.getMessage());
        }
    }

    public void approve(LeaveRequest req, Employee approver) throws SQLException {
        req.setStatus("APPROVED");
        req.setApprovedBy(approver);
        leaveDAO.updateStatus(req, approver.getId());
        // trg_after_leave_approve tetiklenir:
        //   -> leave_balances.used_days otomatik artar
        //   -> audit_logs kaydi otomatik yazilir
    }

    // Birinci seviye onay (Departman Yoneticisi)
    public void approveFirstLevel(LeaveRequest req, Employee departmentManager, String reason) throws SQLException {
        // Onayi is akisina kaydet
        LeaveApprovalWorkflow workflow = new LeaveApprovalWorkflow(
            req, departmentManager, 1, "APPROVED", reason);
        workflowDAO.recordApproval(workflow);

        // Java tarafi yedek yol: DB trigger eksik/eski olsa da IK yoneticilerine ilet.
        try {
            for (Employee hrApprover : resolveHRApprovers(req)) {
                createNotificationIfMissing(hrApprover, req, "FORWARDED");
            }
        } catch (Exception e) {
            System.err.println("[LeaveService] Warning: Could not forward notification to HR: " + e.getMessage());
        }

        logger.logCreate(departmentManager.getId(), "leave_request_approval",
            "First level approved: " + req.getId());
    }

    // Ikinci seviye onay (IK Yoneticisi) - Nihai onay
    public void approveSecondLevel(LeaveRequest req, Employee hrManager, String reason) throws SQLException {
        // Onayi kaydet
        LeaveApprovalWorkflow workflow = new LeaveApprovalWorkflow(
            req, hrManager, 2, "APPROVED", reason);
        workflowDAO.recordApproval(workflow);

        // Izin talebi durumunu APPROVED yap
        req.setStatus("APPROVED");
        req.setApprovedBy(hrManager);
        leaveDAO.updateStatus(req, hrManager.getId());

        // Trigger otomatik calisarak izin bakiyesini dusurur
        logger.logCreate(hrManager.getId(), "leave_request_approval",
            "Final approval: " + req.getId());
    }

    // Birinci seviyede reddet
    public void rejectFirstLevel(LeaveRequest req, Employee departmentManager, String reason) throws SQLException {
        LeaveApprovalWorkflow workflow = new LeaveApprovalWorkflow(
            req, departmentManager, 1, "REJECTED", reason);
        workflowDAO.recordApproval(workflow);

        // Talep durumunu REJECTED yap
        req.setStatus("REJECTED");
        req.setApprovedBy(departmentManager);
        leaveDAO.updateStatus(req, departmentManager.getId());

        logger.logCreate(departmentManager.getId(), "leave_request_approval",
            "First level rejected: " + req.getId());
    }

    // Ikinci seviyede reddet
    public void rejectSecondLevel(LeaveRequest req, Employee hrManager, String reason) throws SQLException {
        LeaveApprovalWorkflow workflow = new LeaveApprovalWorkflow(
            req, hrManager, 2, "REJECTED", reason);
        workflowDAO.recordApproval(workflow);

        // Talep durumunu REJECTED yap
        req.setStatus("REJECTED");
        req.setApprovedBy(hrManager);
        leaveDAO.updateStatus(req, hrManager.getId());

        logger.logCreate(hrManager.getId(), "leave_request_approval",
            "Final rejection: " + req.getId());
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

    // ========== Bildirim Metotlari ==========

    public List<ManagerNotification> getManagerNotifications(Long managerId) throws SQLException {
        return notificationDAO.getAllByManager(managerId);
    }

    public List<ManagerNotification> getUnreadNotifications(Long managerId) throws SQLException {
        return notificationDAO.getUnreadByManager(managerId);
    }

    public int getUnreadNotificationCount(Long managerId) throws SQLException {
        return notificationDAO.getUnreadCount(managerId);
    }

    public void markNotificationAsRead(Long notificationId) throws SQLException {
        notificationDAO.markAsRead(notificationId);
    }

    public void markAllNotificationsAsRead(Long managerId) throws SQLException {
        notificationDAO.markAllAsRead(managerId);
    }

    // ========== Is Akisi Metotlari ==========

    public List<LeaveApprovalWorkflow> getApprovalHistory(Long leaveRequestId) throws SQLException {
        return workflowDAO.getWorkflowHistory(leaveRequestId);
    }

    // Departman yoneticisi icin bekleyen birinci seviye onaylari getir
    public List<LeaveRequest> getPendingForDepartmentManager(Long managerId) throws SQLException {
        List<LeaveRequest> pending = leaveDAO.findPending();
        pending.removeIf(req -> {
            Employee effectiveManager = resolveEffectiveManager(req.getEmployee());
            return effectiveManager == null || !effectiveManager.getId().equals(managerId);
        });
        return pending;
    }

    // IK yoneticisi icin bekleyen ikinci seviye onaylari getir
    public List<LeaveRequest> getPendingForHRManager(Long hrManagerId) throws SQLException {
        List<LeaveRequest> pending = leaveDAO.findPending();
        List<LeaveRequest> result = new ArrayList<>();

        for (LeaveRequest req : pending) {
            List<LeaveApprovalWorkflow> history = workflowDAO.getWorkflowHistory(req.getId());
            boolean firstApproved = history.stream().anyMatch(w ->
                w.getApprovalLevel() == 1 && "APPROVED".equalsIgnoreCase(w.getAction()));
            boolean secondHandled = history.stream().anyMatch(w -> w.getApprovalLevel() == 2);

            if (!firstApproved || secondHandled) {
                continue;
            }

            // IK, dogrudan aliciysa VEYA IK seviyesinde yetkisi varsa onaylayabilir.
            boolean hasForwardedNotification = notificationDAO.getAllByManager(hrManagerId).stream().anyMatch(n ->
                n.getLeaveRequest() != null
                    && n.getLeaveRequest().getId() != null
                    && n.getLeaveRequest().getId().equals(req.getId())
                    && "FORWARDED".equalsIgnoreCase(n.getNotificationType()));

            if (hasForwardedNotification || isHROrAdmin(hrManagerId)) {
                result.add(req);
            }
        }
        return result;
    }

    private void createNotificationIfMissing(Employee manager, LeaveRequest req, String notificationType) throws SQLException {
        if (manager == null || manager.getId() == null || req == null || req.getId() == null) return;

        List<ManagerNotification> existing = notificationDAO.getAllByManager(manager.getId());
        boolean alreadyExists = existing.stream().anyMatch(n ->
            n.getLeaveRequest() != null
                && n.getLeaveRequest().getId() != null
                && n.getLeaveRequest().getId().equals(req.getId())
                && notificationType.equalsIgnoreCase(n.getNotificationType()));

        if (alreadyExists) return;

        ManagerNotification notif = new ManagerNotification();
        notif.setManager(manager);
        notif.setLeaveRequest(req);
        notif.setNotificationType(notificationType);
        notif.setRead(false);
        notificationDAO.createNotification(notif);
    }

    private boolean isHROrAdmin(Long employeeId) {
        if (employeeId == null) return false;
        try {
            Employee e = empService.findById(employeeId);
            if (e == null) return false;
            String role = e.getSystemRole();
            return "HR".equalsIgnoreCase(role) || "ADMIN".equalsIgnoreCase(role);
        } catch (Exception ignored) {
            return false;
        }
    }

    private List<Employee> resolveHRApprovers(LeaveRequest req) throws SQLException {
        List<Employee> allActive = empService.getAllActive();
        List<Employee> hrCandidates = new ArrayList<>();

        for (Employee e : allActive) {
            if (e == null || e.getId() == null || e.getSystemRole() == null) continue;
            String sysRole = e.getSystemRole();
            if ("HR".equalsIgnoreCase(sysRole) || "ADMIN".equalsIgnoreCase(sysRole)) {
                hrCandidates.add(e);
            }
        }

        // Once IK departmanindaki onaylayicilari tercih et.
        List<Employee> preferred = new ArrayList<>();
        for (Employee e : hrCandidates) {
            if (e.getDepartment() != null && e.getDepartment().getName() != null
                    && "Human Resources".equalsIgnoreCase(e.getDepartment().getName())) {
                preferred.add(e);
            }
        }

        if (!preferred.isEmpty()) return preferred;
        return hrCandidates;
    }

    private Employee resolveEffectiveManager(Employee employee) {
        if (employee == null) return null;
        if (employee.getManager() != null && employee.getManager().getId() != null) {
            return employee.getManager();
        }
        if (employee.getDepartment() != null
                && employee.getDepartment().getManager() != null
                && employee.getDepartment().getManager().getId() != null) {
            return employee.getDepartment().getManager();
        }
        return null;
    }
}
