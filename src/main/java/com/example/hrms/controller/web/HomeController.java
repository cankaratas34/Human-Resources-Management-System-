package com.example.hrms.controller.web;

import com.example.hrms.entity.Employee;
import com.example.hrms.entity.Expense;
import com.example.hrms.entity.LeaveBalance;
import com.example.hrms.entity.LeaveRequest;
import com.example.hrms.entity.PerformanceReview;
import com.example.hrms.entity.Project;
import com.example.hrms.repository.DepartmentRepository;
import com.example.hrms.repository.EmployeeRepository;
import com.example.hrms.repository.ExpenseRepository;
import com.example.hrms.repository.LeaveBalanceRepository;
import com.example.hrms.repository.LeaveRequestRepository;
import com.example.hrms.repository.PerformanceReviewRepository;
import com.example.hrms.repository.ProjectMemberRepository;
import com.example.hrms.repository.ProjectRepository;
import com.example.hrms.security.AuthUtils;
import com.example.hrms.security.AuthenticatedUser;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

@Slf4j
@Controller
@RequiredArgsConstructor
public class HomeController {

    private final EmployeeRepository          employeeRepository;
    private final DepartmentRepository        departmentRepository;
    private final LeaveRequestRepository      leaveRequestRepository;
    private final ExpenseRepository           expenseRepository;
    private final LeaveBalanceRepository      leaveBalanceRepository;
    private final PerformanceReviewRepository performanceReviewRepository;
    private final ProjectRepository           projectRepository;
    private final ProjectMemberRepository     projectMemberRepository;

@Getter
    @AllArgsConstructor
    static class ProjectDashboardItem {
        private final Long      id;
        private final String    title;
        private final String    departmentName;
        private final LocalDate startDate;
        private final LocalDate deadline;
        private final int       progress;
        private final long      daysDelayed;
        private final int       teamSize;
    }

@GetMapping({"/", "/home"})
    public String home(@AuthenticationPrincipal AuthenticatedUser principal, Model model) {
        log.debug("Dashboard görüntüleniyor.");
        AuthUtils.currentUser().ifPresent(user -> model.addAttribute("currentUser", user));
        model.addAttribute("totalEmployees",   employeeRepository.count());
        model.addAttribute("totalDepartments", departmentRepository.count());

        buildInsightsDashboard(model);

        if (principal == null) {
            model.addAttribute("pendingLeaves",   0);
            model.addAttribute("pendingExpenses", 0);
            return "index";
        }

        String  role       = principal.getSystemRole();
        Long    empId      = principal.getEmployeeId();
        boolean isEmployee = "EMPLOYEE".equals(role) || "INTERN".equals(role);
        boolean isIntern   = "INTERN".equals(role);
        model.addAttribute("role",       role);
        model.addAttribute("isEmployee", isEmployee);
        model.addAttribute("isIntern",   isIntern);

        if (isEmployee) buildEmployeeDashboard(empId, model);
        else            buildApproverDashboard(role, empId, model);

        buildTeamWidget(role, empId, model);

        return "index";
    }

private void buildInsightsDashboard(Model model) {
        model.addAttribute("recentEmployees",
                employeeRepository.findTop5ByActiveTrueOrderByHireDateDesc());

        List<String> deptLabels = new ArrayList<>();
        List<Long>   deptCounts = new ArrayList<>();
        departmentRepository.findByActiveTrueOrderByCodeAsc().forEach(dept -> {
            long cnt = employeeRepository.countByDepartment_Id(dept.getId());
            if (cnt > 0) {
                deptLabels.add(dept.getName());
                deptCounts.add(cnt);
            }
        });
        model.addAttribute("deptLabels", deptLabels);
        model.addAttribute("deptCounts", deptCounts);

        LocalDate today = LocalDate.now();
        List<ProjectDashboardItem> activeProjects = projectRepository
                .findByStatus("IN_PROGRESS")
                .stream()
                .filter(Project::isActive)
                .map(p -> {
                    int  progress  = computeProgress(p, today);
                    long delayed   = (p.getDeadline() != null && today.isAfter(p.getDeadline()))
                                     ? ChronoUnit.DAYS.between(p.getDeadline(), today) : 0;
                    int  teamSize  = projectMemberRepository.countByProjectId(p.getId());
                    return new ProjectDashboardItem(
                            p.getId(),
                            p.getTitle(),
                            p.getDepartment() != null ? p.getDepartment().getName() : null,
                            p.getStartDate(),
                            p.getDeadline(),
                            progress, delayed, teamSize);
                })
                .toList();
        model.addAttribute("activeProjectItems", activeProjects);
    }

    private static int computeProgress(Project p, LocalDate today) {
        if (p.getStartDate() == null || p.getDeadline() == null) return 0;
        long total   = ChronoUnit.DAYS.between(p.getStartDate(), p.getDeadline());
        if (total <= 0) return 100;
        long elapsed = ChronoUnit.DAYS.between(p.getStartDate(), today);
        return (int) Math.max(0, Math.min(100, elapsed * 100L / total));
    }

private void buildEmployeeDashboard(Long empId, Model model) {
        int year = LocalDate.now().getYear();

        LeaveBalance annualBalance = leaveBalanceRepository
                .findByEmployeeIdAndLeaveTypeAndYear(empId, "Yıllık", (short) year)
                .or(() -> leaveBalanceRepository.findByEmployeeIdAndLeaveTypeAndYear(empId, "ANNUAL_LEAVE", (short) year))
                .orElse(null);
        model.addAttribute("annualLeaveBalance", annualBalance);

        LeaveBalance sickBalance = leaveBalanceRepository
                .findByEmployeeIdAndLeaveTypeAndYear(empId, "Hastalık", (short) year)
                .or(() -> leaveBalanceRepository.findByEmployeeIdAndLeaveTypeAndYear(empId, "SICK_LEAVE", (short) year))
                .orElse(null);
        model.addAttribute("sickLeaveBalance", sickBalance);

        List<LeaveRequest> myLeaves = leaveRequestRepository.findByEmployeeIdOrderByCreatedAtDesc(empId);
        model.addAttribute("myRecentLeaves",  myLeaves.stream().limit(3).toList());
        model.addAttribute("pendingLeaves",   myLeaves.stream().filter(l -> "PENDING".equals(l.getStatus())).count());

        List<Expense> myExpenses = expenseRepository.findByEmployeeIdOrderByCreatedAtDesc(empId);
        model.addAttribute("myRecentExpenses",  myExpenses.stream().limit(3).toList());
        model.addAttribute("pendingExpenses",   myExpenses.stream().filter(e -> "PENDING".equals(e.getStatus())).count());

        List<PerformanceReview> myReviews = performanceReviewRepository.findByEmployeeId(empId);
        myReviews.stream()
                .max(Comparator.comparingInt(PerformanceReview::getReviewYear)
                        .thenComparing(PerformanceReview::getReviewPeriod))
                .ifPresent(latest -> {
                    model.addAttribute("latestPerformanceScore",
                            latest.getScore());
                    model.addAttribute("latestPerformancePeriod",
                            latest.getReviewPeriod() + "/" + latest.getReviewYear());
                });
    }

private void buildTeamWidget(String role, Long empId, Model model) {
        Employee me     = employeeRepository.findById(empId).orElse(null);
        Long     deptId = (me != null && me.getDepartment() != null) ? me.getDepartment().getId() : null;

        List<Employee> teamMembers;
        String         widgetTitle;
        String         deptName = (me != null && me.getDepartment() != null) ? me.getDepartment().getName() : null;

        if ("HR_ADMIN".equals(role)) {
            teamMembers = employeeRepository.findByActiveTrueOrderByLastNameAscFirstNameAsc()
                    .stream().filter(e -> !e.getId().equals(empId)).toList();
            widgetTitle = "Tüm Çalışanlar";
            deptName    = null;
        } else if (deptId != null) {
            teamMembers = employeeRepository.findActiveDepartmentMembersExcluding(deptId, empId);
            widgetTitle = "Departman Ekibim";
        } else {
            teamMembers = List.of();
            widgetTitle = "Departman Ekibim";
        }

        model.addAttribute("teamMembers",      teamMembers);
        model.addAttribute("teamWidgetTitle",   widgetTitle);
        model.addAttribute("teamDeptName",      deptName);
    }

private void buildApproverDashboard(String role, Long empId, Model model) {
        List<LeaveRequest> pendingLeaves;
        List<Expense>      pendingExpenses;

        if ("MANAGER".equals(role)) {
            Employee me     = employeeRepository.findById(empId).orElse(null);
            Long     deptId = (me != null && me.getDepartment() != null) ? me.getDepartment().getId() : null;
            if (deptId != null) {
                pendingLeaves   = leaveRequestRepository.findByEmployeeIdOrManagerId(empId, empId, deptId)
                        .stream().filter(l -> "PENDING".equals(l.getStatus())).toList();
                pendingExpenses = expenseRepository.findByEmployeeIdOrManagerId(empId, empId, deptId)
                        .stream().filter(e -> "PENDING".equals(e.getStatus())).toList();
            } else {
                pendingLeaves   = List.of();
                pendingExpenses = List.of();
            }

        } else if ("HR_MANAGER".equals(role)) {
            Employee me     = employeeRepository.findById(empId).orElse(null);
            Long     deptId = (me != null && me.getDepartment() != null)
                              ? me.getDepartment().getId() : null;
            if (deptId != null) {
                pendingLeaves   = leaveRequestRepository.findForHrManager(empId, deptId)
                        .stream().filter(l -> "PENDING".equals(l.getStatus())).toList();
                pendingExpenses = expenseRepository.findForHrManager(empId, deptId)
                        .stream().filter(e -> "PENDING".equals(e.getStatus())).toList();
            } else {
                pendingLeaves   = leaveRequestRepository.findByStatus("PENDING");
                pendingExpenses = expenseRepository.findByStatus("PENDING");
            }

        } else {
            pendingLeaves   = leaveRequestRepository.findByStatus("PENDING");
            pendingExpenses = expenseRepository.findByStatus("PENDING");
        }

        model.addAttribute("pendingLeaves",              pendingLeaves.size());
        model.addAttribute("pendingExpenses",            pendingExpenses.size());
        model.addAttribute("pendingLeavesForApproval",   pendingLeaves.stream().limit(5).toList());
        model.addAttribute("pendingExpensesForApproval", pendingExpenses.stream().limit(5).toList());
    }
}
