package com.example.hrms.controller.web;

import com.example.hrms.common.dto.ServiceResponse;
import com.example.hrms.dto.LeaveRequestDto;
import com.example.hrms.entity.LeaveApprovalWorkflow;
import com.example.hrms.entity.LeaveBalance;
import com.example.hrms.entity.LeaveRequest;
import com.example.hrms.repository.EmployeeRepository;
import com.example.hrms.security.AuthenticatedUser;
import com.example.hrms.service.ILeaveService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Controller
@RequestMapping("/leaves")
@RequiredArgsConstructor
public class LeaveWebController {

    private static final Map<String, String> FORM_LEAVE_TYPES = new LinkedHashMap<>();
    static {
        FORM_LEAVE_TYPES.put("Yıllık",   "Yıllık İzin");
        FORM_LEAVE_TYPES.put("Hastalık", "Hastalık İzni");
        FORM_LEAVE_TYPES.put("Mazeret",  "Mazeret İzni");
        FORM_LEAVE_TYPES.put("Ücretsiz", "Ücretsiz İzin");
    }

    private static final Map<String, String> LEAVE_TYPE_LABELS = new LinkedHashMap<>();
    static {
        LEAVE_TYPE_LABELS.put("ANNUAL_LEAVE",      "Yıllık İzin");
        LEAVE_TYPE_LABELS.put("SICK_LEAVE",        "Hastalık İzni");
        LEAVE_TYPE_LABELS.put("MATERNITY_LEAVE",   "Doğum İzni");
        LEAVE_TYPE_LABELS.put("UNPAID_LEAVE",      "Ücretsiz İzin");
        LEAVE_TYPE_LABELS.put("PATERNITY_LEAVE",   "Babalık İzni");
        LEAVE_TYPE_LABELS.put("MARRIAGE_LEAVE",    "Mazeret İzni");
        LEAVE_TYPE_LABELS.put("BEREAVEMENT_LEAVE", "Ölüm İzni");
        LEAVE_TYPE_LABELS.put("Yıllık",   "Yıllık İzin");
        LEAVE_TYPE_LABELS.put("Hastalık", "Hastalık İzni");
        LEAVE_TYPE_LABELS.put("Mazeret",  "Mazeret İzni");
        LEAVE_TYPE_LABELS.put("Ücretsiz", "Ücretsiz İzin");
    }

    private static String toDbShort(String englishCode) {
        return switch (englishCode != null ? englishCode : "") {
            case "ANNUAL_LEAVE"                                      -> "Yıllık";
            case "SICK_LEAVE"                                        -> "Hastalık";
            case "MARRIAGE_LEAVE"                                    -> "Mazeret";
            case "UNPAID_LEAVE", "MATERNITY_LEAVE",
                 "PATERNITY_LEAVE", "BEREAVEMENT_LEAVE"             -> "Ücretsiz";
            default -> null;
        };
    }

    private final ILeaveService leaveService;
    private final EmployeeRepository employeeRepository;

    @GetMapping
    public String list(@AuthenticationPrincipal AuthenticatedUser principal, Model model,
                       @RequestParam(required = false) String keyword,
                       @RequestParam(required = false) String leaveTypeFilter,
                       @RequestParam(required = false) String statusFilter) {
        String role  = principal != null ? principal.getSystemRole() : null;
        Long   empId = principal != null ? principal.getEmployeeId() : null;
        if (role == null || empId == null) return "redirect:/login";

        List<LeaveRequest> requests = leaveService.getLeaveList(role, empId).stream()
                .filter(r -> keyword == null || keyword.isBlank() || r.getEmployee() == null ||
                        (r.getEmployee().getFirstName() + " " + r.getEmployee().getLastName())
                                .toLowerCase().contains(keyword.toLowerCase()))
                .filter(r -> leaveTypeFilter == null || leaveTypeFilter.isBlank() ||
                        leaveTypeFilter.equals(r.getLeaveType()))
                .filter(r -> statusFilter == null || statusFilter.isBlank() ||
                        statusFilter.equals(r.getStatus()))
                .collect(Collectors.toList());

        Set<Long> canApproveSet = buildCanApproveSet(requests, role, empId);

        boolean canSubmit = !"HR_ADMIN".equals(role);
        boolean isIntern  = "INTERN".equals(role);

        List<LeaveBalance> balances = leaveService.getBalanceByEmployee(empId);

        if (isIntern) {
            balances = balances.stream()
                    .filter(b -> List.of("SICK_LEAVE", "MARRIAGE_LEAVE", "Hastalık", "Mazeret")
                            .contains(b.getLeaveType()))
                    .toList();
        }

        Map<String, Integer> balanceMap = new LinkedHashMap<>();
        for (LeaveBalance b : balances) {
            String dbShort = toDbShort(b.getLeaveType());
            if (dbShort != null) balanceMap.merge(dbShort, b.getAvailableDays(), Integer::sum);
        }

        Map<String, Long> statusCounts = new java.util.HashMap<>();
        statusCounts.put("PENDING",  0L);
        statusCounts.put("APPROVED", 0L);
        statusCounts.put("REJECTED", 0L);
        requests.stream()
                .collect(Collectors.groupingBy(LeaveRequest::getStatus, Collectors.counting()))
                .forEach(statusCounts::put);

        model.addAttribute("leaveRequests",    requests);
        model.addAttribute("canApproveSet",    canApproveSet);
        model.addAttribute("currentEmployeeId", empId);
        model.addAttribute("canSubmit",        canSubmit);
        model.addAttribute("isIntern",         isIntern);
        model.addAttribute("leaveTypeLabels",  LEAVE_TYPE_LABELS);
        model.addAttribute("formLeaveTypes",   FORM_LEAVE_TYPES);
        model.addAttribute("balanceMap",       balanceMap);
        model.addAttribute("balances",         balances);
        model.addAttribute("keyword",          keyword);
        model.addAttribute("leaveTypeFilter",  leaveTypeFilter);
        model.addAttribute("statusFilter",     statusFilter);
        model.addAttribute("statusCounts", statusCounts);
        return "leaves/list";
    }

    @PostMapping("/submit")
    public String submit(@AuthenticationPrincipal AuthenticatedUser principal,
                         @RequestParam String leaveType,
                         @RequestParam LocalDate startDate,
                         @RequestParam LocalDate endDate,
                         @RequestParam(required = false) String reason,
                         RedirectAttributes ra) {
        String role  = principal != null ? principal.getSystemRole() : null;
        Long   empId = principal != null ? principal.getEmployeeId() : null;
        if (role == null || empId == null) {
            ra.addFlashAttribute("infoMessage", "Oturum bulunamadı.");
            ra.addFlashAttribute("alertSuccess", false);
            return "redirect:/leaves";
        }
        if (startDate != null && startDate.isBefore(LocalDate.now())) {
            ra.addFlashAttribute("infoMessage", "Başlangıç tarihi geçmiş bir tarih olamaz.");
            ra.addFlashAttribute("alertSuccess", false);
            return "redirect:/leaves";
        }
        LeaveRequestDto dto = LeaveRequestDto.builder()
                .leaveType(leaveType)
                .startDate(startDate)
                .endDate(endDate)
                .reason(reason)
                .build();
        ServiceResponse<LeaveRequestDto> result = leaveService.createLeaveRequest(dto, role, empId);
        ra.addFlashAttribute("infoMessage", result.getMessage());
        ra.addFlashAttribute("alertSuccess", result.isSuccessful());
        return "redirect:/leaves";
    }

    @PostMapping("/approve/{id}")
    public String approve(@PathVariable Long id,
                          @AuthenticationPrincipal AuthenticatedUser principal,
                          RedirectAttributes ra) {
        String role       = principal != null ? principal.getSystemRole() : null;
        Long   approverId = principal != null ? principal.getEmployeeId() : null;
        if (role == null || approverId == null) {
            ra.addFlashAttribute("infoMessage", "Oturum bulunamadı.");
            ra.addFlashAttribute("alertSuccess", false);
            return "redirect:/leaves";
        }
        ServiceResponse<LeaveRequestDto> result =
                leaveService.approveLeaveRequest(id, "APPROVED", null, role, approverId);
        ra.addFlashAttribute("infoMessage", result.getMessage());
        ra.addFlashAttribute("alertSuccess", result.isSuccessful());
        return "redirect:/leaves";
    }

    @PostMapping("/reject/{id}")
    public String reject(@PathVariable Long id,
                         @AuthenticationPrincipal AuthenticatedUser principal,
                         @RequestParam(required = false) String reason,
                         RedirectAttributes ra) {
        String role       = principal != null ? principal.getSystemRole() : null;
        Long   approverId = principal != null ? principal.getEmployeeId() : null;
        if (role == null || approverId == null) {
            ra.addFlashAttribute("infoMessage", "Oturum bulunamadı.");
            ra.addFlashAttribute("alertSuccess", false);
            return "redirect:/leaves";
        }
        ServiceResponse<LeaveRequestDto> result =
                leaveService.approveLeaveRequest(id, "REJECTED", reason, role, approverId);
        ra.addFlashAttribute("infoMessage", result.getMessage());
        ra.addFlashAttribute("alertSuccess", result.isSuccessful());
        return "redirect:/leaves";
    }

    @PostMapping("/cancel/{id}")
    public String cancel(@PathVariable Long id,
                         RedirectAttributes ra) {
        leaveService.cancel(id);
        ra.addFlashAttribute("infoMessage", "İzin talebi iptal edildi.");
        ra.addFlashAttribute("alertSuccess", true);
        return "redirect:/leaves";
    }

    @GetMapping("/balances")
    public String balances(@AuthenticationPrincipal AuthenticatedUser principal,
                           @RequestParam(required = false) Long employeeId,
                           Model model) {
        String role      = principal != null ? principal.getSystemRole() : null;
        Long   currentId = principal != null ? principal.getEmployeeId() : null;
        Long   targetId  = employeeId != null ? employeeId : currentId;

        if ("HR_ADMIN".equals(role)) {
            model.addAttribute("employees",
                    employeeRepository.findByActiveTrueOrderByLastNameAscFirstNameAsc()
                            .stream()
                            .filter(e -> !e.getId().equals(currentId))
                            .toList());
        } else if ("HR_MANAGER".equals(role)) {
            model.addAttribute("employees",
                    employeeRepository.findByActiveTrueOrderByLastNameAscFirstNameAsc()
                            .stream()
                            .filter(e -> !"HR_ADMIN".equals(e.getSystemRole()))
                            .toList());
        } else if ("MANAGER".equals(role)) {
            var team = new java.util.ArrayList<>(
                    employeeRepository.findByManager_Id(currentId));
            employeeRepository.findById(currentId).ifPresent(team::add);
            model.addAttribute("employees", team);
        } else {
            model.addAttribute("employees",
                    currentId != null
                            ? employeeRepository.findById(currentId).map(List::of).orElse(List.of())
                            : List.of());
        }

        if (targetId != null) {
            model.addAttribute("balances", leaveService.getBalanceByEmployee(targetId));
            model.addAttribute("selectedEmployeeId", targetId);
        }
        model.addAttribute("leaveTypeLabels", LEAVE_TYPE_LABELS);
        model.addAttribute("formLeaveTypes", FORM_LEAVE_TYPES);
        return "leaves/balances";
    }

private Set<Long> buildCanApproveSet(List<LeaveRequest> requests, String role, Long empId) {
        Long hrDeptId = leaveService.getHrDeptId();
        Set<Long> set = new HashSet<>();

        for (LeaveRequest lr : requests) {
            if (!"PENDING".equals(lr.getStatus())) continue;

            String  reqRole    = lr.getEmployee().getSystemRole();
            boolean isIntern   = "INTERN".equals(reqRole);
            boolean isHrEmp    = "EMPLOYEE".equals(reqRole)
                    && lr.getEmployee().getDepartment() != null
                    && hrDeptId != null
                    && lr.getEmployee().getDepartment().getId().equals(hrDeptId);
            boolean isOtherEmp = "EMPLOYEE".equals(reqRole) && !isHrEmp;

            List<LeaveApprovalWorkflow> wfs = lr.getApprovalWorkflows();

            boolean managerApproved = lr.getEmployee().getManager() != null
                    && wfs.stream().anyMatch(w ->
                    w.getApprover().getId().equals(lr.getEmployee().getManager().getId())
                            && "APPROVED".equals(w.getStatus()));

            boolean hrMgrApproved = wfs.stream().anyMatch(w ->
                    "HR_MANAGER".equals(w.getApprover().getSystemRole())
                            && "APPROVED".equals(w.getStatus()));

            boolean can = switch (role) {
                case "MANAGER" -> (isOtherEmp || isIntern)
                        && lr.getEmployee().getManager() != null
                        && lr.getEmployee().getManager().getId().equals(empId);
                case "HR_MANAGER" ->
                        isHrEmp || "MANAGER".equals(reqRole) || (isOtherEmp && managerApproved)
                        || (isIntern && lr.getEmployee().getManager() != null
                            && lr.getEmployee().getManager().getId().equals(empId));
                case "HR_ADMIN" ->
                        "HR_MANAGER".equals(reqRole)
                        || (isHrEmp && hrMgrApproved)
                        || ("MANAGER".equals(reqRole) && hrMgrApproved);
                default -> false;
            };
            if (can) set.add(lr.getId());
        }
        return set;
    }
}
