package hrms.service;

import hrms.dao.PerformanceReviewDAO;
import hrms.domain.Employee;
import hrms.domain.PerformanceReview;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;


public class PerformanceService {

    private final PerformanceReviewDAO perfDAO = new PerformanceReviewDAO();
    private final EmployeeService employeeService = new EmployeeService();

    public PerformanceReview submitReview(Employee actor, Employee target, String period,
                                          int technical, int softSkills, String feedback) throws SQLException {
        if (actor == null || target == null) {
            throw new IllegalArgumentException("Reviewer and employee are required.");
        }
        if (period == null || period.trim().isEmpty()) {
            throw new IllegalArgumentException("Review period is required.");
        }

        if (isIntern(actor)) {
            throw new IllegalStateException("Intern users cannot create reviews.");
        }

        boolean directHr = isHrOrAdmin(actor);
        if (!directHr && !isManager(actor)) {
            throw new IllegalStateException("Only manager or HR users can create reviews.");
        }

        if (!directHr) {
            if (!sameDepartment(actor, target)) {
                throw new IllegalStateException("Managers can review only employees in their own department.");
            }
            if (actor.getId().equals(target.getId())) {
                throw new IllegalStateException("Managers cannot review themselves.");
            }
        }

        PerformanceReview review = new PerformanceReview.Builder(target, actor, period.trim())
                .technicalScore(technical)
                .softSkillsScore(softSkills)
                .feedback(feedback == null ? "" : feedback.trim())
                .reviewDate(LocalDate.now())
                .submittedBy(actor)
                .workflowStatus(directHr ? "DIRECT_HR_FINAL" : "PENDING_HR")
                .hrAction(directHr ? "DIRECT_HR" : null)
                .finalizedBy(directHr ? actor : null)
                .build();

        perfDAO.save(review);
        return review;
    }

    public List<Employee> getReviewableEmployees(Employee actor) throws SQLException {
        if (actor == null || isIntern(actor)) {
            return new ArrayList<>();
        }
        if (isHrOrAdmin(actor)) {
            return employeeService.getAllActive();
        }
        if (isManager(actor)) {
            return employeeService.getByDepartment(actor.getDepartment().getId()).stream()
                    .filter(e -> !e.getId().equals(actor.getId()))
                    .collect(Collectors.toList());
        }
        return new ArrayList<>();
    }

    public List<PerformanceReview> getVisibleByPeriod(Employee viewer, String period) throws SQLException {
        List<PerformanceReview> reviews = perfDAO.findByPeriod(period);
        if (isHrOrAdmin(viewer)) {
            return reviews;
        }
        if (isManager(viewer)) {
            Long deptId = viewer.getDepartment().getId();
            return reviews.stream()
                    .filter(r -> r.getReviewer().getId().equals(viewer.getId())
                            || (r.getEmployee().getDepartment() != null
                            && deptId.equals(r.getEmployee().getDepartment().getId())))
                    .collect(Collectors.toList());
        }
        return reviews.stream()
                .filter(r -> r.getEmployee().getId().equals(viewer.getId()))
                .filter(this::isFinalForEmployee)
                .collect(Collectors.toList());
    }

    public List<PerformanceReview> getVisibleByEmployee(Employee viewer, Long employeeId) throws SQLException {
        List<PerformanceReview> reviews = perfDAO.findByEmployee(employeeId);
        if (isHrOrAdmin(viewer)) {
            return reviews;
        }
        if (isManager(viewer)) {
            if (viewer.getId().equals(employeeId)) {
                return reviews.stream().filter(this::isFinalForEmployee).collect(Collectors.toList());
            }
            Employee selected = employeeService.findById(employeeId);
            if (selected == null || selected.getDepartment() == null
                    || !viewer.getDepartment().getId().equals(selected.getDepartment().getId())) {
                throw new IllegalStateException("Managers can view reviews only in their own department.");
            }
            return reviews;
        }
        if (!viewer.getId().equals(employeeId)) {
            throw new IllegalStateException("You can view only your own reviews.");
        }
        return reviews.stream().filter(this::isFinalForEmployee).collect(Collectors.toList());
    }

    public List<PerformanceReview> getPendingForHr(Employee hrUser) throws SQLException {
        ensureHrApprover(hrUser);
        return perfDAO.findPendingForHr();
    }

    public void approvePendingReview(Employee hrUser, Long reviewId) throws SQLException {
        ensureHrApprover(hrUser);
        perfDAO.approveReview(reviewId, hrUser.getId());
    }

    public void editAndFinalizePendingReview(Employee hrUser, Long reviewId,
                                             int technical, int softSkills, String feedback) throws SQLException {
        ensureHrApprover(hrUser);
        if (technical < 1 || technical > 5 || softSkills < 1 || softSkills > 5) {
            throw new IllegalArgumentException("Scores must be between 1 and 5.");
        }
        perfDAO.editAndFinalizeReview(reviewId, hrUser.getId(), technical, softSkills,
                feedback == null ? "" : feedback.trim());
    }

    public PerformanceReview getById(Long id) throws SQLException {
        return perfDAO.findById(id);
    }

    private boolean isFinalForEmployee(PerformanceReview review) {
        String status = review.getWorkflowStatus();
        if (status == null) return true;
        String s = status.toUpperCase(Locale.ROOT);
        return "APPROVED_FINAL".equals(s) || "EDITED_FINAL".equals(s) || "DIRECT_HR_FINAL".equals(s);
    }

    private boolean isHrOrAdmin(Employee e) {
        String role = e.getSystemRole();
        return "HR".equalsIgnoreCase(role) || "ADMIN".equalsIgnoreCase(role);
    }

    private boolean isManager(Employee e) {
        return "MANAGER".equalsIgnoreCase(e.getSystemRole());
    }

    private boolean isIntern(Employee e) {
        return e.getRole() != null && "Intern".equalsIgnoreCase(e.getRole().getTitle());
    }

    private boolean sameDepartment(Employee a, Employee b) {
        return a.getDepartment() != null && b.getDepartment() != null
                && a.getDepartment().getId().equals(b.getDepartment().getId());
    }

    private void ensureHrApprover(Employee hrUser) {
        if (hrUser == null || !isHrOrAdmin(hrUser) || isIntern(hrUser)) {
            throw new IllegalStateException("Only HR/Admin can approve or edit manager reviews.");
        }
    }
}
