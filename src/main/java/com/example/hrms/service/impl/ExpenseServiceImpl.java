package com.example.hrms.service.impl;

import com.example.hrms.common.dto.PaginationMeta;
import com.example.hrms.common.dto.ServiceResponse;
import com.example.hrms.dto.ExpenseDto;
import com.example.hrms.entity.*;
import com.example.hrms.repository.*;
import com.example.hrms.service.IExpenseService;
import com.example.hrms.specification.ExpenseSpecification;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Slf4j
@Service
@Transactional
@RequiredArgsConstructor
public class ExpenseServiceImpl implements IExpenseService {

    private final ExpenseRepository expenseRepository;
    private final EmployeeRepository employeeRepository;
    private final ExpenseCategoryLimitRepository categoryLimitRepository;
    private final ManagerNotificationRepository notificationRepository;
    private final LeaveRequestRepository leaveRequestRepository;

@Override
    public ServiceResponse<ExpenseDto> createExpense(ExpenseDto dto, String role, Long empId) {
        if ("HR_ADMIN".equals(role) || "INTERN".equals(role))
            return ServiceResponse.failure("Rolünüz harcama talebi oluşturamaz.");

        if (dto.getAmount() == null || dto.getAmount().compareTo(java.math.BigDecimal.ZERO) <= 0)
            return ServiceResponse.failure("Tutar sıfırdan büyük olmalıdır.");

        if (leaveRequestRepository.countApprovedLeaveOnDate(empId, LocalDate.now()) > 0)
            return ServiceResponse.failure("İzinli olduğunuz bir günde harcama talebi oluşturamazsınız.");

        LocalDateTime startOfDay = LocalDate.now().atStartOfDay();
        LocalDateTime endOfDay   = startOfDay.plusDays(1);
        if (expenseRepository.countSameDayCategory(empId, dto.getCategory(), startOfDay, endOfDay) > 0)
            return ServiceResponse.failure("Bu kategori için bugün zaten bir harcama talebinde bulundunuz.");

        ExpenseCategoryLimit limit = categoryLimitRepository
                .findByRoleAndCategory(role, dto.getCategory()).orElse(null);
        if (limit == null)
            return ServiceResponse.failure(
                    "'" + dto.getCategory() + "' kategorisi ve rolünüz için harcama politikası bulunamadı.");
        if (!limit.isAllowed())
            return ServiceResponse.failure(
                    "Rolünüz '" + dto.getCategory() + "' kategorisinde harcama yapamaz.");
        if (dto.getAmount().compareTo(limit.getMaxAmount()) > 0)
            return ServiceResponse.failure(
                    "'" + dto.getCategory() + "' kategorisindeki bütçeniz " + limit.getMaxAmount() + " ₺. "
                    + "Girdiğiniz " + dto.getAmount() + " ₺ bu limiti aşmaktadır.");

        Employee emp = employeeRepository.findById(empId)
                .orElseThrow(() -> new EntityNotFoundException("Employee not found: " + empId));

        Expense expense = Expense.builder()
                .employee(emp)
                .category(dto.getCategory())
                .amount(dto.getAmount())
                .description(dto.getDescription())
                .status("PENDING")
                .build();
        expenseRepository.save(expense);
        log.info("Expense created | id={}, employeeId={}, category={}", expense.getId(), empId, dto.getCategory());

        Long approverId = resolveApprover(role, emp);
        if (approverId != null) {
            String name = emp.getFirstName() + " " + emp.getLastName();
            sendNotification(approverId, name + " çalışanı " + dto.getCategory()
                    + " kategorisinde " + dto.getAmount() + " ₺ harcama talebi oluşturdu.");
        }

        return ServiceResponse.successMessage("Harcama talebi oluşturuldu.");
    }

@Override
    public ServiceResponse<ExpenseDto> approveExpense(Long expenseId, String action, String notes,
                                                       String role, Long approverId) {
        Expense expense = expenseRepository.findById(expenseId).orElse(null);
        if (expense == null) return ServiceResponse.failure("Harcama talebi bulunamadı.");
        if (!"PENDING".equals(expense.getStatus())) return ServiceResponse.failure("Bu talep daha önce işleme alınmış.");

        String reqRole  = expense.getEmployee().getSystemRole();
        Long   hrDeptId = getHrDeptId();

        final boolean canApprove;
        if ("MANAGER".equals(role)) {
            Employee approver = employeeRepository.findById(approverId).orElse(null);
            Long approverDept = (approver != null && approver.getDepartment() != null)
                                ? approver.getDepartment().getId() : null;
            Long targetDept   = expense.getEmployee().getDepartment() != null
                                ? expense.getEmployee().getDepartment().getId() : null;
            canApprove = "EMPLOYEE".equals(reqRole)
                    && expense.getEmployee().getManager() != null
                    && expense.getEmployee().getManager().getId().equals(approverId)
                    && approverDept != null
                    && approverDept.equals(targetDept);
        } else if ("HR_MANAGER".equals(role)) {
            canApprove = "MANAGER".equals(reqRole)
                    || (("EMPLOYEE".equals(reqRole) || "INTERN".equals(reqRole))
                        && expense.getEmployee().getDepartment() != null
                        && expense.getEmployee().getDepartment().getId().equals(hrDeptId));
        } else if ("HR_ADMIN".equals(role)) {
            canApprove = "HR_MANAGER".equals(reqRole);
        } else {
            canApprove = false;
        }

        if (!canApprove)
            return ServiceResponse.failure("Bu harcamayı onaylama yetkiniz yok.");

        expense.setStatus("APPROVED".equals(action) ? "APPROVED" : "REJECTED");
        expenseRepository.save(expense);
        log.info("Expense {} | id={}, approver={}", action.toLowerCase(), expenseId, approverId);

        String notesText = (notes != null && !notes.isBlank()) ? " Not: " + notes : "";
        String actionLabel = "APPROVED".equals(action) ? "onaylandı" : "reddedildi";
        sendNotification(expense.getEmployee().getId(),
                expense.getCategory() + " harcamanız ("
                + expense.getAmount() + " ₺) " + actionLabel + "." + notesText);

        return ServiceResponse.successMessage("APPROVED".equals(action)
                ? "Harcama talebi onaylandı." : "Harcama talebi reddedildi.");
    }

@Override
    @Transactional(readOnly = true)
    public List<Expense> getExpenseList(String role, Long empId) {
        Long hrDeptId = getHrDeptId();
        return switch (role) {
            case "EMPLOYEE", "INTERN" ->
                    expenseRepository.findByEmployeeIdOrderByCreatedAtDesc(empId);
            case "MANAGER" -> {
                Employee me = employeeRepository.findById(empId)
                        .orElseThrow(() -> new EntityNotFoundException("Employee not found: " + empId));
                Long deptId = me.getDepartment() != null ? me.getDepartment().getId() : null;
                yield deptId != null
                        ? expenseRepository.findByEmployeeIdOrManagerId(empId, empId, deptId)
                        : expenseRepository.findByEmployeeIdOrderByCreatedAtDesc(empId);
            }
            case "HR_MANAGER" ->
                    hrDeptId != null
                            ? expenseRepository.findForHrManager(empId, hrDeptId)
                            : expenseRepository.findAll();
            default ->
                    expenseRepository.findAll();
        };
    }

@Override
    @Transactional(readOnly = true)
    public Long getHrDeptId() {
        return employeeRepository.findFirstByUser_RoleAndActiveTrue("HR_MANAGER")
                .map(e -> e.getDepartment() != null ? e.getDepartment().getId() : null)
                .orElse(null);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ExpenseCategoryLimit> getAllowedCategories(String role) {
        return categoryLimitRepository.findByRoleOrderByCategoryAsc(role).stream()
                .filter(ExpenseCategoryLimit::isAllowed)
                .toList();
    }

@Override
    public Expense submit(Expense expense) {
        if (expense.getEmployee() != null) {
            Employee emp = expense.getEmployee();
            Long approverId = resolveApprover(emp.getSystemRole(), emp);
            if (approverId != null) {
                sendNotification(approverId,
                        emp.getFirstName() + " " + emp.getLastName()
                        + " çalışanı " + expense.getCategory()
                        + " kategorisinde " + expense.getAmount() + " ₺ harcama talebi oluşturdu.");
            }
        }
        expense.setStatus("PENDING");
        log.info("Expense submitted (legacy) | employeeId={}",
                expense.getEmployee() != null ? expense.getEmployee().getId() : null);
        return expenseRepository.save(expense);
    }

    @Override
    public void approve(Long expenseId, Long approverId, String notes) {
        String role = employeeRepository.findById(approverId)
                .map(Employee::getSystemRole).orElse("EMPLOYEE");
        ServiceResponse<ExpenseDto> result = approveExpense(expenseId, "APPROVED", notes, role, approverId);
        if (!result.isSuccessful())
            throw new IllegalArgumentException(result.getMessage());
    }

    @Override
    public void reject(Long expenseId, Long approverId, String notes) {
        String role = employeeRepository.findById(approverId)
                .map(Employee::getSystemRole).orElse("EMPLOYEE");
        ServiceResponse<ExpenseDto> result = approveExpense(expenseId, "REJECTED", notes, role, approverId);
        if (!result.isSuccessful())
            throw new IllegalArgumentException(result.getMessage());
    }

    @Override
    public void markReimbursed(Long expenseId) {
        Expense expense = findOrThrow(expenseId);
        expense.setStatus("REIMBURSED");
        expenseRepository.save(expense);
        log.info("Expense reimbursed | id={}", expenseId);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Expense> getByEmployee(Long employeeId) {
        return expenseRepository.findByEmployeeIdOrderByCreatedAtDesc(employeeId);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Expense> getPending() {
        return expenseRepository.findByStatus("PENDING");
    }

    @Override
    @Transactional(readOnly = true)
    public List<Expense> getByStatus(String status) {
        return expenseRepository.findByStatus(status);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Expense> findById(Long id) {
        return expenseRepository.findById(id);
    }

    @Override
    @Transactional(readOnly = true)
    public ServiceResponse<ExpenseDto> findPage(String status, String category, String keyword, Pageable pageable) {
        Specification<Expense> spec = ExpenseSpecification.forPage(status, category, keyword);
        Page<Expense> pg = expenseRepository.findAll(spec, pageable);
        PaginationMeta meta = PaginationMeta.builder()
                .page(pg.getNumber()).size(pg.getSize())
                .totalElements(pg.getTotalElements()).totalPages(pg.getTotalPages())
                .build();
        return ServiceResponse.successList(pg.map(this::toDto).getContent(), meta);
    }

    @Override
    public ServiceResponse<ExpenseDto> submitExpense(ExpenseDto dto, Long employeeId) {
        Employee employee = employeeRepository.findById(employeeId)
                .orElseThrow(() -> new EntityNotFoundException("Employee not found: " + employeeId));
        return createExpense(dto, employee.getSystemRole(), employeeId);
    }

private Long resolveApprover(String role, Employee emp) {
        return switch (role) {
            case "EMPLOYEE" -> {
                Long hrDeptId = getHrDeptId();
                if (emp.getDepartment() != null && hrDeptId != null
                        && emp.getDepartment().getId().equals(hrDeptId))
                    yield employeeRepository.findFirstByUser_RoleAndActiveTrue("HR_MANAGER")
                            .map(Employee::getId).orElse(null);
                yield emp.getManager() != null ? emp.getManager().getId() : null;
            }
            case "MANAGER" ->
                    employeeRepository.findFirstByUser_RoleAndActiveTrue("HR_MANAGER")
                            .map(Employee::getId).orElse(null);
            case "HR_MANAGER" ->
                    employeeRepository.findFirstByUser_RoleAndActiveTrue("HR_ADMIN")
                            .map(Employee::getId).orElse(null);
            default -> null;
        };
    }

    private void sendNotification(Long recipientId, String message) {
        employeeRepository.findById(recipientId).ifPresent(recipient ->
                notificationRepository.save(ManagerNotification.builder()
                        .employee(recipient)
                        .message(message)
                        .build()));
    }

    private Expense findOrThrow(Long id) {
        return expenseRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Expense not found: " + id));
    }

    private ExpenseDto toDto(Expense e) {
        return ExpenseDto.builder()
                .id(e.getId())
                .employeeId(e.getEmployee().getId())
                .employeeFullName(e.getEmployee().getFirstName() + " " + e.getEmployee().getLastName())
                .description(e.getDescription())
                .amount(e.getAmount())
                .category(e.getCategory())
                .status(e.getStatus())
                .expenseDate(e.getCreatedAt() != null ? e.getCreatedAt().toLocalDate() : null)
                .createdAt(e.getCreatedAt())
                .build();
    }
}
