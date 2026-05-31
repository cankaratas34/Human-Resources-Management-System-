package hrms.service;

import hrms.dao.*;
import hrms.domain.*;

import java.sql.SQLException;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.HashMap;
import java.util.List;
import java.util.Map;


public class ReportingService {

    private final EmployeeDAO employeeDAO = new EmployeeDAO();
    private final AttendanceDAO attendanceDAO = new AttendanceDAO();
    private final LeaveRequestDAO leaveRequestDAO = new LeaveRequestDAO();
    private final ExpenseDAO expenseDAO = new ExpenseDAO();
    private final ShiftDAO shiftDAO = new ShiftDAO();
    private final PerformanceReviewDAO performanceDAO = new PerformanceReviewDAO();

    /**
     * Gets overall HR metrics for dashboard
     */
    public Map<String, Object> getHRDashboardMetrics() throws SQLException {
        Map<String, Object> metrics = new HashMap<>();

        // Calisan metrikleri
        List<Employee> activeEmployees = employeeDAO.findAllActive();
        List<Employee> inactiveEmployeesList = employeeDAO.findAllInactive();
        int inactiveEmployees = inactiveEmployeesList.size();
        int totalEmployees = activeEmployees.size(); // "toplam" sayisina sadece aktif calisanlar dahil edilir
        metrics.put("totalEmployees", totalEmployees);
        metrics.put("activeEmployees", activeEmployees.size());
        metrics.put("inactiveEmployees", inactiveEmployees);

        // Devam metrikleri (bugun)
        int presentToday = 0;
        int absentToday = 0;
        LocalDate today = LocalDate.now();
        for (Employee emp : activeEmployees) {
            Attendance att = attendanceDAO.findByEmployeeAndDate(emp.getId(), today);
            if (att != null) {
                if ("PRESENT".equalsIgnoreCase(att.getStatus())) presentToday++;
                else absentToday++;
            }
        }
        metrics.put("presentToday", presentToday);
        metrics.put("absentToday", absentToday);

        // Izin metrikleri
        List<LeaveRequest> pendingLeaves = leaveRequestDAO.findByStatus("PENDING");
        metrics.put("pendingLeaveRequests", pendingLeaves.size());

        // Masraf metrikleri - modul semasi hazir degilse sifirlara dus.
        try {
            List<Expense> pendingExpenses = expenseDAO.findPending();
            double totalPendingAmount = pendingExpenses.stream()
                    .mapToDouble(Expense::getAmount).sum();
            metrics.put("pendingExpenses", pendingExpenses.size());
            metrics.put("totalPendingAmount", totalPendingAmount);
        } catch (SQLException ex) {
            if (isMissingObjectError(ex)) {
                System.out.println("[ReportingService] Warning: Expense table not found. Dashboard expense cards set to 0.");
                metrics.put("pendingExpenses", 0);
                metrics.put("totalPendingAmount", 0.0);
            } else {
                throw ex;
            }
        }

        return metrics;
    }

    private boolean isMissingObjectError(SQLException ex) {
        String message = ex.getMessage();
        return message != null && message.toLowerCase().contains("invalid object name");
    }

    /**
     * Gets attendance report for a date range
     */
    public Map<String, Object> getAttendanceReport(LocalDate startDate, LocalDate endDate) throws SQLException {
        Map<String, Object> report = new HashMap<>();
        List<Attendance> attendances = attendanceDAO.findAllRecent();

        // Tarih araligina gore filtrele
        attendances.removeIf(a -> a.getWorkDate().isBefore(startDate) || a.getWorkDate().isAfter(endDate));

        int total = attendances.size();
        long present = attendances.stream().filter(a -> "PRESENT".equalsIgnoreCase(a.getStatus())).count();
        long absent = attendances.stream().filter(a -> "ABSENT".equalsIgnoreCase(a.getStatus())).count();
        long late = attendances.stream().filter(a -> "LATE".equalsIgnoreCase(a.getStatus())).count();
        long onLeave = attendances.stream().filter(a -> "ON_LEAVE".equalsIgnoreCase(a.getStatus())).count();
        long holiday = attendances.stream().filter(a -> "HOLIDAY".equalsIgnoreCase(a.getStatus())).count();

        report.put("totalRecords", total);
        report.put("present", present);
        report.put("absent", absent);
        report.put("late", late);
        report.put("onLeave", onLeave);
        report.put("holiday", holiday);
        report.put("attendanceRate", total > 0 ? (present * 100.0 / total) : 0);

        return report;
    }

    /**
     * Gets expense report by status
     */
    public Map<String, Object> getExpenseReport() throws SQLException {
        Map<String, Object> report = new HashMap<>();

        List<Expense> pending = expenseDAO.findByStatus("PENDING");
        List<Expense> approved = expenseDAO.findByStatus("APPROVED");
        List<Expense> reimbursed = expenseDAO.findByStatus("REIMBURSED");
        List<Expense> rejected = expenseDAO.findByStatus("REJECTED");

        double pendingAmount = pending.stream().mapToDouble(Expense::getAmount).sum();
        double approvedAmount = approved.stream().mapToDouble(Expense::getAmount).sum();
        double reimbursedAmount = reimbursed.stream().mapToDouble(Expense::getAmount).sum();

        report.put("pendingCount", pending.size());
        report.put("pendingAmount", pendingAmount);
        report.put("approvedCount", approved.size());
        report.put("approvedAmount", approvedAmount);
        report.put("reimbursedCount", reimbursed.size());
        report.put("reimbursedAmount", reimbursedAmount);
        report.put("rejectedCount", rejected.size());
        report.put("totalAmount", pendingAmount + approvedAmount + reimbursedAmount);

        return report;
    }

    /**
     * Gets leave statistics report
     */
    public Map<String, Object> getLeaveReport() throws SQLException {
        Map<String, Object> report = new HashMap<>();

        List<LeaveRequest> all = leaveRequestDAO.findAll();
        long pending = all.stream().filter(l -> "PENDING".equalsIgnoreCase(l.getStatus())).count();
        long approved = all.stream().filter(l -> "APPROVED".equalsIgnoreCase(l.getStatus())).count();
        long rejected = all.stream().filter(l -> "REJECTED".equalsIgnoreCase(l.getStatus())).count();

        report.put("totalLeaveRequests", all.size());
        report.put("pendingRequests", pending);
        report.put("approvedRequests", approved);
        report.put("rejectedRequests", rejected);
        report.put("approvalRate", all.size() > 0 ? (approved * 100.0 / all.size()) : 0);

        return report;
    }

    /**
     * Gets performance statistics
     */
    public Map<String, Object> getPerformanceReport() throws SQLException {
        Map<String, Object> report = new HashMap<>();

        List<PerformanceReview> reviews = performanceDAO.findRecentReviews();

        if (reviews.isEmpty()) {
            report.put("totalReviews", 0);
            report.put("averageRating", 0.0);
            return report;
        }

        double avgRating = reviews.stream()
                .mapToDouble(r -> r.getOverallRating().doubleValue())
                .average()
                .orElse(0);

        report.put("totalReviews", reviews.size());
        report.put("averageRating", Math.round(avgRating * 100.0) / 100.0);

        return report;
    }

    /**
     * Gets employee-specific metrics
     */
    public Map<String, Object> getEmployeeMetrics(Long employeeId) throws SQLException {
        Map<String, Object> metrics = new HashMap<>();

        Employee emp = employeeDAO.findById(employeeId);
        if (emp == null) {
            throw new IllegalArgumentException("Employee not found");
        }

        // Bu ayki devam
        LocalDate today = LocalDate.now();
        LocalDate monthStart = LocalDate.of(today.getYear(), today.getMonth(), 1);
        List<Attendance> monthAttendances = attendanceDAO.findByEmployee(employeeId);
        monthAttendances.removeIf(a -> a.getWorkDate().isBefore(monthStart));

        long presentThisMonth = monthAttendances.stream()
                .filter(a -> "PRESENT".equalsIgnoreCase(a.getStatus())).count();
        long lateThisMonth = monthAttendances.stream()
                .filter(a -> "LATE".equalsIgnoreCase(a.getStatus())).count();
        long absenceThisMonth = monthAttendances.stream()
                .filter(a -> "ABSENT".equalsIgnoreCase(a.getStatus())).count();

        metrics.put("employeeName", emp.getFullName());
        metrics.put("presentThisMonth", presentThisMonth);
        metrics.put("lateThisMonth", lateThisMonth);
        metrics.put("absenceThisMonth", absenceThisMonth);

        // Bekleyen masraflar
        List<Expense> empExpenses = expenseDAO.findByEmployee(employeeId);
        List<Expense> pendingExp = expenseDAO.findPending();
        pendingExp.removeIf(e -> !e.getEmployee().getId().equals(employeeId));

        double pendingAmount = pendingExp.stream().mapToDouble(Expense::getAmount).sum();
        metrics.put("totalExpenses", empExpenses.size());
        metrics.put("pendingExpenses", pendingExp.size());
        metrics.put("pendingAmount", pendingAmount);

        return metrics;
    }

    /**
     * Gets department-level statistics
     */
    public Map<String, Object> getDepartmentStats(Long departmentId) throws SQLException {
        Map<String, Object> stats = new HashMap<>();

        List<Employee> activeEmployees = employeeDAO.findByDepartment(departmentId);
        List<Employee> allEmployees = employeeDAO.findByDepartmentForReporting(departmentId);
        int inactiveCount = Math.max(0, allEmployees.size() - activeEmployees.size());

        stats.put("totalEmployees", allEmployees.size());
        stats.put("activeEmployees", activeEmployees.size());
        stats.put("inactiveEmployees", inactiveCount);

        return stats;
    }
}

