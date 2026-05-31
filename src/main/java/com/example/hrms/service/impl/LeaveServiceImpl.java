package com.example.hrms.service.impl;

import com.example.hrms.common.dto.PaginationMeta;
import com.example.hrms.common.dto.ServiceResponse;
import com.example.hrms.common.dto.UserSummaryDto;
import com.example.hrms.dto.LeaveRequestDto;
import com.example.hrms.entity.*;
import com.example.hrms.repository.*;
import com.example.hrms.service.ILeaveService;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Slf4j
@Service
@Transactional
@RequiredArgsConstructor
public class LeaveServiceImpl implements ILeaveService {

    private final LeaveRequestRepository leaveRequestRepository;
    private final LeaveBalanceRepository leaveBalanceRepository;
    private final LeaveApprovalWorkflowRepository leaveApprovalWorkflowRepository;
    private final ManagerNotificationRepository managerNotificationRepository;
    private final EmployeeRepository employeeRepository;
    private final ShiftAssignmentRepository shiftAssignmentRepository;
    private final LeaveBalanceEnsurer leaveBalanceEnsurer;

@Override
    @Transactional(readOnly = true)
    public ServiceResponse<LeaveRequestDto> findPage(Pageable pageable, String status, String keyword) {
        Specification<LeaveRequest> spec = com.example.hrms.specification.LeaveRequestSpecification
                .forPage(status, keyword, null);
        Page<LeaveRequest> page = leaveRequestRepository.findAll(spec, pageable);
        PaginationMeta meta = PaginationMeta.builder()
                .page(page.getNumber()).size(page.getSize())
                .totalElements(page.getTotalElements()).totalPages(page.getTotalPages())
                .build();
        List<LeaveRequestDto> dtos = page.getContent().stream().map(this::toDto).collect(Collectors.toList());
        return ServiceResponse.successList(dtos, meta);
    }

    private LeaveRequestDto toDto(LeaveRequest lr) {
        Employee emp = lr.getEmployee();
        UserSummaryDto empDto = emp == null ? null : UserSummaryDto.builder()
                .username(emp.getEmail())
                .fullName(emp.getFirstName() + " " + emp.getLastName())
                .build();
        return LeaveRequestDto.builder()
                .id(lr.getId())
                .employee(empDto)
                .leaveType(lr.getLeaveType())
                .startDate(lr.getStartDate())
                .endDate(lr.getEndDate())
                .totalDays(lr.getTotalDays() != null ? lr.getTotalDays().intValue() : 0)
                .status(lr.getStatus())
                .reason(lr.getReason())
                .createdAt(lr.getCreatedAt())
                .build();
    }

private static String izinAdi(String type) {
        return switch (type != null ? type : "") {
            case "Yıllık",   "ANNUAL_LEAVE"      -> "Yıllık İzin";
            case "Hastalık", "SICK_LEAVE"        -> "Hastalık İzni";
            case "Mazeret",  "MARRIAGE_LEAVE"    -> "Mazeret İzni";
            case "Ücretsiz", "UNPAID_LEAVE",
                 "MATERNITY_LEAVE", "PATERNITY_LEAVE", "BEREAVEMENT_LEAVE" -> "Ücretsiz İzin";
            default -> type;
        };
    }

    private static String toBalanceType(String dbShort) {
        return switch (dbShort != null ? dbShort : "") {
            case "Yıllık"   -> "ANNUAL_LEAVE";
            case "Hastalık" -> "SICK_LEAVE";
            case "Mazeret"  -> "MARRIAGE_LEAVE";
            case "Ücretsiz" -> "UNPAID_LEAVE";
            default         -> dbShort;
        };
    }

    private static final java.util.Set<String> VALID_LEAVE_TYPES = java.util.Set.of(
            "Yıllık", "Hastalık", "Mazeret", "Ücretsiz"
    );

    @Override
    public ServiceResponse<LeaveRequestDto> createLeaveRequest(LeaveRequestDto dto, String role, Long empId) {
        if ("HR_ADMIN".equals(role))
            return ServiceResponse.failure("HR Direktörü izin talebi oluşturamaz.");

        String leaveType = dto.getLeaveType() != null ? dto.getLeaveType().trim() : null;
        if (leaveType == null || !VALID_LEAVE_TYPES.contains(leaveType))
            return ServiceResponse.failure("Geçersiz izin türü: " + dto.getLeaveType()
                    + ". Kabul edilenler: Yıllık, Hastalık, Mazeret, Ücretsiz.");
        dto.setLeaveType(leaveType);

        if ("INTERN".equals(role)
                && !List.of("Hastalık", "Mazeret").contains(dto.getLeaveType()))
            return ServiceResponse.failure(
                    "Stajyerler yalnızca Hastalık İzni ve Mazeret İzni talep edebilir.");

        LocalDate today = LocalDate.now();
        if (dto.getStartDate().isBefore(today))
            return ServiceResponse.failure("Başlangıç tarihi geçmiş bir tarih olamaz.");
        if (dto.getStartDate().isAfter(dto.getEndDate()))
            return ServiceResponse.failure("Bitiş tarihi başlangıç tarihinden önce olamaz.");

        long totalDays = ChronoUnit.DAYS.between(dto.getStartDate(), dto.getEndDate()) + 1;

        Employee emp = employeeRepository.findById(empId)
                .orElseThrow(() -> new EntityNotFoundException("Employee not found: " + empId));

        List<LocalDate> allDays = dto.getStartDate().datesUntil(dto.getEndDate().plusDays(1))
                .collect(Collectors.toList());
        boolean allWeekend = allDays.stream().allMatch(d ->
                d.getDayOfWeek() == DayOfWeek.SATURDAY || d.getDayOfWeek() == DayOfWeek.SUNDAY);
        if (allWeekend) {
            boolean hasShift = shiftAssignmentRepository.existsByEmployee_IdAndShiftDateBetween(
                    empId, dto.getStartDate(), dto.getEndDate());
            if (!hasShift)
                return ServiceResponse.failure(
                        "Yalnızca hafta sonu günlerini kapsayan izin talebi oluşturulamaz.");
        }

        if ("Yıllık".equals(dto.getLeaveType())) {
            long daysSinceHire = ChronoUnit.DAYS.between(emp.getHireDate(), today);
            if (daysSinceHire < 365)
                return ServiceResponse.failure("Yıllık izin için en az 365 gün çalışma süresi gerekmektedir.");
        }

        if (leaveRequestRepository.countOverlap(empId, dto.getStartDate(), dto.getEndDate()) > 0)
            return ServiceResponse.failure("Bu tarih aralığı için zaten bir izin talebiniz bulunmaktadır.");

        if (leaveRequestRepository.existsByEmployee_IdAndLeaveTypeAndStatus(empId, dto.getLeaveType(), "PENDING"))
            return ServiceResponse.failure("Bu izin türü için bekleyen bir talebiniz zaten mevcut.");

        String leaveTypeShort = dto.getLeaveType();
        String balanceKey     = toBalanceType(leaveTypeShort);
        short  balanceYear    = (short) dto.getStartDate().getYear();

        leaveBalanceEnsurer.ensureTurkishBalance(emp, leaveTypeShort, balanceKey, balanceYear);

        LeaveBalance balance = leaveBalanceRepository
                .findByEmployeeIdAndLeaveTypeAndYear(empId, leaveTypeShort, balanceYear)
                .or(() -> leaveBalanceRepository.findByEmployeeIdAndLeaveTypeAndYear(empId, balanceKey, balanceYear))
                .orElse(null);

        if (balance != null && balance.getAvailableDays() < totalDays)
            return ServiceResponse.failure("Yetersiz bakiye. Kalan: " + balance.getAvailableDays() + " gün.");

        LeaveRequest request = LeaveRequest.builder()
                .employee(emp)
                .leaveType(dto.getLeaveType())
                .startDate(dto.getStartDate())
                .endDate(dto.getEndDate())
                .totalDays(BigDecimal.valueOf(totalDays))
                .reason(dto.getReason())
                .status("PENDING")
                .build();
        try {
            leaveRequestRepository.save(request);
        } catch (org.springframework.dao.DataIntegrityViolationException e) {
            log.warn("Leave request save failed (constraint violation) | employeeId={}, leaveType={}", empId, dto.getLeaveType(), e);
            return ServiceResponse.failure("İzin talebi kaydedilemedi. Lütfen izin türünü ve tarihleri kontrol edin.");
        }
        log.info("Leave request created | id={}, employeeId={}", request.getId(), empId);

        Long firstApproverId = getFirstApprover(role, emp);
        if (firstApproverId != null) {
            String name = emp.getFirstName() + " " + emp.getLastName();
            sendNotification(firstApproverId, name + " çalışanı " + totalDays + " günlük "
                    + izinAdi(dto.getLeaveType()) + " talebinde bulundu ("
                    + dto.getStartDate() + " – " + dto.getEndDate() + ").");
        }

        return ServiceResponse.successMessage("İzin talebi oluşturuldu.");
    }

@Override
    public ServiceResponse<LeaveRequestDto> approveLeaveRequest(Long requestId, String action,
                                                                  String comments, String role, Long approverId) {
        if ("INTERN".equals(role) || "EMPLOYEE".equals(role))
            return ServiceResponse.failure("İzin taleplerini onaylama yetkiniz yok.");

        LeaveRequest request = leaveRequestRepository.findById(requestId).orElse(null);
        if (request == null) return ServiceResponse.failure("İzin talebi bulunamadı.");
        if (!"PENDING".equals(request.getStatus()))
            return ServiceResponse.failure("Bu talep daha önce işleme alınmış.");

        List<LocalDate> days = request.getStartDate()
                .datesUntil(request.getEndDate().plusDays(1)).collect(Collectors.toList());
        boolean allWeekend = days.stream().allMatch(d ->
                d.getDayOfWeek() == DayOfWeek.SATURDAY || d.getDayOfWeek() == DayOfWeek.SUNDAY);
        if (allWeekend) {
            boolean hasShift = shiftAssignmentRepository.existsByEmployee_IdAndShiftDateBetween(
                    request.getEmployee().getId(), request.getStartDate(), request.getEndDate());
            if (!hasShift)
                return ServiceResponse.failure(
                        "Bu talep, vardiya ataması olmayan hafta sonu günlerini kapsıyor. Onaylanamaz.");
        }

        String reqRole = request.getEmployee().getSystemRole();
        Long hrDeptId = getHrDeptId();
        Optional<Employee> hrManagerOpt = employeeRepository.findFirstByUser_RoleAndActiveTrue("HR_MANAGER");
        Optional<Employee> hrAdminOpt   = employeeRepository.findFirstByUser_RoleAndActiveTrue("HR_ADMIN");

        boolean isIntern   = "INTERN".equals(reqRole);
        boolean isHrEmp    = "EMPLOYEE".equals(reqRole)
                && request.getEmployee().getDepartment() != null
                && request.getEmployee().getDepartment().getId().equals(hrDeptId);
        boolean isOtherEmp = "EMPLOYEE".equals(reqRole) && !isHrEmp;

        List<LeaveApprovalWorkflow> workflows = request.getApprovalWorkflows();

        boolean managerHasApproved = request.getEmployee().getManager() != null
                && workflows.stream().anyMatch(w ->
                w.getApprover().getId().equals(request.getEmployee().getManager().getId())
                        && "APPROVED".equals(w.getStatus()));

        boolean hrManagerHasApproved = workflows.stream().anyMatch(w ->
                "HR_MANAGER".equals(w.getApprover().getSystemRole())
                        && "APPROVED".equals(w.getStatus()));

        boolean canApprove = switch (role) {
            case "MANAGER" -> {
                Employee approver  = employeeRepository.findById(approverId).orElse(null);
                Long approverDept  = (approver != null && approver.getDepartment() != null)
                                     ? approver.getDepartment().getId() : null;
                Long targetDept    = request.getEmployee().getDepartment() != null
                                     ? request.getEmployee().getDepartment().getId() : null;
                yield (isOtherEmp || isIntern)
                        && request.getEmployee().getManager() != null
                        && request.getEmployee().getManager().getId().equals(approverId)
                        && approverDept != null
                        && approverDept.equals(targetDept);
            }
            case "HR_MANAGER" -> isHrEmp || "MANAGER".equals(reqRole) || (isOtherEmp && managerHasApproved)
                    || (isIntern && request.getEmployee().getManager() != null
                        && request.getEmployee().getManager().getId().equals(approverId));
            case "HR_ADMIN"   -> "HR_MANAGER".equals(reqRole)
                    || (isHrEmp && hrManagerHasApproved)
                    || ("MANAGER".equals(reqRole) && hrManagerHasApproved);
            default -> false;
        };
        if (!canApprove)
            return ServiceResponse.failure("Bu adımda bu talebi onaylama yetkiniz yok.");

        boolean alreadyActed = workflows.stream()
                .anyMatch(w -> w.getApprover().getId().equals(approverId));
        if (alreadyActed)
            return ServiceResponse.failure("Bu talep üzerinde daha önce işlem yaptınız.");

        Employee approverEmp = employeeRepository.findById(approverId)
                .orElseThrow(() -> new EntityNotFoundException("Approver not found: " + approverId));
        LeaveApprovalWorkflow workflow = LeaveApprovalWorkflow.builder()
                .leaveRequest(request)
                .approver(approverEmp)
                .status(action)
                .comments(comments)
                .build();
        leaveApprovalWorkflowRepository.save(workflow);
        log.info("Leave workflow recorded | requestId={}, approver={}, action={}", requestId, approverId, action);

        if ("APPROVED".equals(action)) {
            Long nextApproverId = null;
            boolean notifyAdminInfoOnly = false;

            if ("MANAGER".equals(role) && isOtherEmp) {
                nextApproverId = hrManagerOpt.map(Employee::getId).orElse(null);
            } else if ("HR_MANAGER".equals(role) && isOtherEmp) {
                notifyAdminInfoOnly = true;
            } else if ("HR_MANAGER".equals(role) && (isHrEmp || "MANAGER".equals(reqRole))) {
                nextApproverId = hrAdminOpt.map(Employee::getId).orElse(null);
            }

            if (nextApproverId != null) {
                String empName = request.getEmployee().getFirstName() + " " + request.getEmployee().getLastName();
                sendNotification(nextApproverId,
                        empName + " çalışanının " + izinAdi(request.getLeaveType())
                        + " talebi ilk onayı geçti. Nihai onayınızı bekliyor.");
                sendNotification(request.getEmployee().getId(),
                        "İzin talebiniz ilk onayı geçti ve nihai onay bekliyor.");
            } else {
                request.setStatus("APPROVED");
                leaveRequestRepository.save(request);

                leaveBalanceRepository.findByEmployeeIdAndLeaveTypeAndYear(
                                request.getEmployee().getId(),
                                request.getLeaveType(),
                                (short) request.getStartDate().getYear())
                        .or(() -> leaveBalanceRepository.findByEmployeeIdAndLeaveTypeAndYear(
                                request.getEmployee().getId(),
                                toBalanceType(request.getLeaveType()),
                                (short) request.getStartDate().getYear()))
                        .ifPresent(bal -> {
                            bal.setUsedDays(bal.getUsedDays().add(request.getTotalDays()));
                            leaveBalanceRepository.save(bal);
                        });

                sendNotification(request.getEmployee().getId(),
                        izinAdi(request.getLeaveType()) + " talebiniz onaylandı: "
                        + request.getStartDate() + " – " + request.getEndDate() + ".");

                if (notifyAdminInfoOnly) {
                    hrAdminOpt.ifPresent(admin -> sendNotification(admin.getId(),
                            request.getEmployee().getFirstName() + " " + request.getEmployee().getLastName()
                            + " çalışanının " + izinAdi(request.getLeaveType())
                            + " talebi HR Uzmanı tarafından onaylandı (bilgi amaçlı)."));
                }
            }
        } else {
            request.setStatus("REJECTED");
            leaveRequestRepository.save(request);

            sendNotification(request.getEmployee().getId(),
                    izinAdi(request.getLeaveType()) + " talebiniz reddedildi. Not: "
                    + (comments != null && !comments.isBlank() ? comments : "—"));

            if ("HR_MANAGER".equals(role)) {
                hrAdminOpt.ifPresent(admin -> sendNotification(admin.getId(),
                        request.getEmployee().getFirstName() + " " + request.getEmployee().getLastName()
                        + " çalışanının " + izinAdi(request.getLeaveType())
                        + " talebi HR Uzmanı tarafından reddedildi (bilgi amaçlı)."));
            }
        }

        return ServiceResponse.successMessage(
                "APPROVED".equals(action) ? "İzin talebi onaylandı." : "İzin talebi reddedildi.");
    }

@Override
    @Transactional(readOnly = true)
    public List<LeaveRequest> getLeaveList(String role, Long empId) {
        Long hrDeptId = getHrDeptId();
        return switch (role) {
            case "INTERN", "EMPLOYEE" ->
                    leaveRequestRepository.findByEmployeeIdOrderByCreatedAtDesc(empId);
            case "MANAGER" -> {
                Employee me = employeeRepository.findById(empId)
                        .orElseThrow(() -> new EntityNotFoundException("Employee not found: " + empId));
                Long deptId = me.getDepartment() != null ? me.getDepartment().getId() : null;
                yield deptId != null
                        ? leaveRequestRepository.findByEmployeeIdOrManagerId(empId, empId, deptId)
                        : leaveRequestRepository.findByEmployeeIdOrderByCreatedAtDesc(empId);
            }
            case "HR_MANAGER" ->
                    hrDeptId != null
                            ? leaveRequestRepository.findForHrManager(empId, hrDeptId)
                            : leaveRequestRepository.findAll();
            default ->
                    leaveRequestRepository.findAll();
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
    public LeaveRequest submit(LeaveRequest request) {
        request.setStatus("PENDING");
        LeaveRequest saved = leaveRequestRepository.save(request);
        if (request.getEmployee() != null && request.getEmployee().getManager() != null) {
            Employee manager = request.getEmployee().getManager();
            String empName = request.getEmployee().getFirstName() + " " + request.getEmployee().getLastName();
            long days = request.getTotalDays() != null ? request.getTotalDays().longValue() : 0L;
            sendNotification(manager.getId(),
                    empName + " çalışanı " + days + " günlük "
                    + izinAdi(request.getLeaveType()) + " talebinde bulundu ("
                    + request.getStartDate() + " – " + request.getEndDate() + ").");
        }
        log.info("Leave request submitted (legacy) | id={}", saved.getId());
        return saved;
    }

@Override
    public void approve(Long requestId, Long approverId) {
        String role = employeeRepository.findById(approverId)
                .map(Employee::getSystemRole).orElse("EMPLOYEE");
        approveLeaveRequest(requestId, "APPROVED", null, role, approverId);
    }

    @Override
    public void reject(Long requestId, Long approverId, String reason) {
        String role = employeeRepository.findById(approverId)
                .map(Employee::getSystemRole).orElse("EMPLOYEE");
        approveLeaveRequest(requestId, "REJECTED", reason, role, approverId);
    }

    @Override
    public void cancel(Long requestId) {
        LeaveRequest request = leaveRequestRepository.findById(requestId)
                .orElseThrow(() -> new EntityNotFoundException("Leave request not found: " + requestId));

        if ("APPROVED".equals(request.getStatus())) {
            String balanceKey = toBalanceType(request.getLeaveType());
            leaveBalanceRepository.findByEmployeeIdAndLeaveTypeAndYear(
                            request.getEmployee().getId(),
                            balanceKey,
                            (short) request.getStartDate().getYear())
                    .ifPresent(bal -> {
                        BigDecimal restore = request.getTotalDays() != null
                                ? request.getTotalDays() : java.math.BigDecimal.ZERO;
                        bal.setUsedDays(bal.getUsedDays().subtract(restore).max(java.math.BigDecimal.ZERO));
                        leaveBalanceRepository.save(bal);
                        log.info("Balance restored on cancel | employeeId={}, type={}, days={}",
                                request.getEmployee().getId(), balanceKey, restore);
                    });
        }

        request.setStatus("REJECTED");
        leaveRequestRepository.save(request);
        log.info("Leave request cancelled (saved as REJECTED) | id={}", requestId);
    }

    @Override
    public void approveFirstLevel(Long requestId, Long managerId, String reason) {
        approveLeaveRequest(requestId, "APPROVED", reason, "MANAGER", managerId);
    }

    @Override
    public void approveSecondLevel(Long requestId, Long hrManagerId, String reason) {
        approveLeaveRequest(requestId, "APPROVED", reason, "HR_MANAGER", hrManagerId);
    }

    @Override
    public void rejectFirstLevel(Long requestId, Long managerId, String reason) {
        approveLeaveRequest(requestId, "REJECTED", reason, "MANAGER", managerId);
    }

    @Override
    public void rejectSecondLevel(Long requestId, Long hrManagerId, String reason) {
        approveLeaveRequest(requestId, "REJECTED", reason, "HR_MANAGER", hrManagerId);
    }

@Override
    @Transactional(readOnly = true)
    public List<LeaveRequest> getPending() {
        return leaveRequestRepository.findByStatus("PENDING");
    }

    @Override
    @Transactional(readOnly = true)
    public List<LeaveRequest> getByEmployee(Long employeeId) {
        return leaveRequestRepository.findByEmployeeIdOrderByCreatedAtDesc(employeeId);
    }

    @Override
    public List<LeaveBalance> getBalanceByEmployee(Long employeeId) {
        List<LeaveBalance> existing = leaveBalanceRepository.findByEmployeeId(employeeId);
        if (!existing.isEmpty()) return existing;

        Employee emp = employeeRepository.findById(employeeId).orElse(null);
        if (emp == null) return existing;

        short year = (short) java.time.Year.now().getValue();
        java.util.Map<String, Integer> defaults = new java.util.LinkedHashMap<>();
        defaults.put("ANNUAL_LEAVE", 14);
        defaults.put("SICK_LEAVE", 10);
        defaults.put("MARRIAGE_LEAVE", 5);
        defaults.forEach((type, days) -> leaveBalanceRepository.save(
                LeaveBalance.builder()
                        .employee(emp).leaveType(type).year(year)
                        .totalEntitlement(BigDecimal.valueOf(days))
                        .usedDays(BigDecimal.ZERO)
                        .build()));
        return leaveBalanceRepository.findByEmployeeId(employeeId);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ManagerNotification> getNotificationsForManager(Long managerId) {
        return managerNotificationRepository.findByEmployeeIdOrderByCreatedAtDesc(managerId);
    }

    @Override
    public void markNotificationRead(Long notificationId) {
        managerNotificationRepository.findById(notificationId).ifPresent(n -> {
            n.setRead(true);
            managerNotificationRepository.save(n);
        });
    }

private Long getFirstApprover(String role, Employee emp) {
        return switch (role) {
            case "INTERN" -> emp.getManager() != null ? emp.getManager().getId() : null;
            case "EMPLOYEE" -> {
                Optional<Employee> hrManager = employeeRepository.findFirstByUser_RoleAndActiveTrue("HR_MANAGER");
                if (hrManager.isPresent()
                        && emp.getDepartment() != null
                        && hrManager.get().getDepartment() != null
                        && emp.getDepartment().getId().equals(hrManager.get().getDepartment().getId()))
                    yield hrManager.get().getId();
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
                managerNotificationRepository.save(ManagerNotification.builder()
                        .employee(recipient)
                        .message(message)
                        .build()));
    }
}
