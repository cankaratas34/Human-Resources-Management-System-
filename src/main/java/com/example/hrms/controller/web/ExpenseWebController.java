package com.example.hrms.controller.web;

import com.example.hrms.common.dto.ServiceResponse;
import com.example.hrms.dto.ExpenseDto;
import com.example.hrms.entity.Expense;
import com.example.hrms.entity.ExpenseCategoryLimit;
import com.example.hrms.security.AuthenticatedUser;
import com.example.hrms.service.IExpenseService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Slf4j
@Controller
@RequestMapping("/expenses")
@RequiredArgsConstructor
public class ExpenseWebController {

    private final IExpenseService expenseService;

    @GetMapping
    public String list(@AuthenticationPrincipal AuthenticatedUser principal,
                       @RequestParam(required = false) String status,
                       Model model) {
        String role  = principal != null ? principal.getSystemRole() : null;
        Long   empId = principal != null ? principal.getEmployeeId() : null;
        if (role == null || empId == null) return "redirect:/login";

        List<Expense> allExpenses = expenseService.getExpenseList(role, empId);

        List<Expense> expenses = (status != null && !status.isBlank())
                ? allExpenses.stream()
                        .filter(e -> status.equals(e.getStatus()))
                        .collect(Collectors.toList())
                : allExpenses;

        Set<Long> canApproveSet = buildCanApproveSet(allExpenses, role, empId);

        boolean canSubmit = !"HR_ADMIN".equals(role) && !"INTERN".equals(role);

        List<ExpenseCategoryLimit> allowedCategories =
                canSubmit ? expenseService.getAllowedCategories(role) : List.of();

        model.addAttribute("expenses", expenses);
        model.addAttribute("canApproveSet", canApproveSet);
        model.addAttribute("currentEmployeeId", empId);
        model.addAttribute("canSubmit", canSubmit);
        model.addAttribute("allowedCategories", allowedCategories);
        model.addAttribute("selectedStatus", status);
        return "expenses/list";
    }

    @PostMapping("/submit")
    public String submit(@AuthenticationPrincipal AuthenticatedUser principal,
                         @RequestParam String category,
                         @RequestParam BigDecimal amount,
                         @RequestParam String description,
                         RedirectAttributes ra) {
        String role  = principal != null ? principal.getSystemRole() : null;
        Long   empId = principal != null ? principal.getEmployeeId() : null;
        if (role == null || empId == null) {
            ra.addFlashAttribute("infoMessage", "Oturum bulunamadı.");
            ra.addFlashAttribute("alertSuccess", false);
            return "redirect:/expenses";
        }
        ExpenseDto dto = ExpenseDto.builder()
                .category(category)
                .amount(amount)
                .description(description)
                .build();
        ServiceResponse<ExpenseDto> result = expenseService.createExpense(dto, role, empId);
        ra.addFlashAttribute("infoMessage", result.getMessage());
        ra.addFlashAttribute("alertSuccess", result.isSuccessful());
        return "redirect:/expenses";
    }

    @PostMapping("/approve/{id}")
    public String approve(@PathVariable Long id,
                          @AuthenticationPrincipal AuthenticatedUser principal,
                          @RequestParam(required = false) String notes,
                          RedirectAttributes ra) {
        String role       = principal != null ? principal.getSystemRole() : null;
        Long   approverId = principal != null ? principal.getEmployeeId() : null;
        if (role == null || approverId == null) {
            ra.addFlashAttribute("infoMessage", "Oturum bulunamadı.");
            ra.addFlashAttribute("alertSuccess", false);
            return "redirect:/expenses";
        }
        ServiceResponse<ExpenseDto> result =
                expenseService.approveExpense(id, "APPROVED", notes, role, approverId);
        ra.addFlashAttribute("infoMessage", result.getMessage());
        ra.addFlashAttribute("alertSuccess", result.isSuccessful());
        return "redirect:/expenses";
    }

    @PostMapping("/reject/{id}")
    public String reject(@PathVariable Long id,
                         @AuthenticationPrincipal AuthenticatedUser principal,
                         @RequestParam(required = false) String notes,
                         RedirectAttributes ra) {
        String role       = principal != null ? principal.getSystemRole() : null;
        Long   approverId = principal != null ? principal.getEmployeeId() : null;
        if (role == null || approverId == null) {
            ra.addFlashAttribute("infoMessage", "Oturum bulunamadı.");
            ra.addFlashAttribute("alertSuccess", false);
            return "redirect:/expenses";
        }
        ServiceResponse<ExpenseDto> result =
                expenseService.approveExpense(id, "REJECTED", notes, role, approverId);
        ra.addFlashAttribute("infoMessage", result.getMessage());
        ra.addFlashAttribute("alertSuccess", result.isSuccessful());
        return "redirect:/expenses";
    }

    @PostMapping("/reimburse/{id}")
    public String reimburse(@PathVariable Long id,
                            @AuthenticationPrincipal AuthenticatedUser principal,
                            RedirectAttributes ra) {
        String role = principal != null ? principal.getSystemRole() : null;
        if (!"HR_ADMIN".equals(role)) {
            ra.addFlashAttribute("infoMessage", "Yalnızca HR Direktörü ödeme işareti yapabilir.");
            ra.addFlashAttribute("alertSuccess", false);
            return "redirect:/expenses";
        }
        expenseService.markReimbursed(id);
        ra.addFlashAttribute("infoMessage", "Harcama ödendi olarak işaretlendi.");
        ra.addFlashAttribute("alertSuccess", true);
        return "redirect:/expenses";
    }

private Set<Long> buildCanApproveSet(List<Expense> expenses, String role, Long empId) {
        Long hrDeptId = expenseService.getHrDeptId();
        Set<Long> set = new HashSet<>();

        for (Expense ex : expenses) {
            if (!"PENDING".equals(ex.getStatus())) continue;

            String reqRole = ex.getEmployee().getSystemRole();

            boolean can =
                    ("MANAGER".equals(role)
                            && "EMPLOYEE".equals(reqRole)
                            && ex.getEmployee().getManager() != null
                            && ex.getEmployee().getManager().getId().equals(empId))
                    ||
                    ("HR_MANAGER".equals(role)
                            && "MANAGER".equals(reqRole))
                    ||
                    ("HR_MANAGER".equals(role)
                            && ("EMPLOYEE".equals(reqRole) || "INTERN".equals(reqRole))
                            && ex.getEmployee().getDepartment() != null
                            && hrDeptId != null
                            && ex.getEmployee().getDepartment().getId().equals(hrDeptId))
                    ||
                    ("HR_ADMIN".equals(role)
                            && "HR_MANAGER".equals(reqRole));

            if (can) set.add(ex.getId());
        }
        return set;
    }
}
