package com.example.hrms.controller.web;

import com.example.hrms.dto.AssignShiftForm;
import com.example.hrms.dto.CreateShiftForm;
import com.example.hrms.entity.ShiftAssignment;
import com.example.hrms.exception.BusinessException;
import com.example.hrms.repository.EmployeeRepository;
import com.example.hrms.security.AuthenticatedUser;
import com.example.hrms.service.IShiftService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;
import java.util.List;
import org.springframework.web.bind.annotation.RequestParam;

@Slf4j
@Controller
@RequestMapping("/shifts")
@RequiredArgsConstructor
public class ShiftWebController {

    private final IShiftService shiftService;
    private final EmployeeRepository employeeRepository;

@GetMapping
    public String index(@AuthenticationPrincipal AuthenticatedUser principal, Model model,
                        @RequestParam(required = false) String keyword,
                        @RequestParam(required = false) String workTypeFilter) {
        String role   = principal.getSystemRole();
        Long   empId  = principal.getEmployeeId();

        if (!"HR_ADMIN".equals(role)) return "redirect:/shifts/my-shifts";

        Long deptId = deptIdOf(empId);
        LocalDate today = LocalDate.now();
        List<ShiftAssignment> all = shiftService.getAssignmentsByRole(role, empId, deptId);

        var shifts = shiftService.getActiveOrderedByTime().stream()
                .filter(s -> keyword == null || keyword.isBlank() || s.getName() == null ||
                        s.getName().toLowerCase().contains(keyword.toLowerCase()))
                .filter(s -> workTypeFilter == null || workTypeFilter.isBlank() ||
                        workTypeFilter.equalsIgnoreCase(s.getWorkingModel()))
                .toList();
        model.addAttribute("shifts", shifts);
        model.addAttribute("keyword",        keyword);
        model.addAttribute("workTypeFilter", workTypeFilter);
        model.addAttribute("todayAssignments",
                all.stream().filter(sa -> sa.getShiftDate().equals(today)).toList());
        model.addAttribute("upcomingAssignments",
                all.stream().filter(sa -> sa.getShiftDate().isAfter(today)).toList());
        model.addAttribute("assignForm", new AssignShiftForm());
        model.addAttribute("employees",
                employeeRepository.findAll().stream()
                        .filter(e -> e.isActive()
                                && !"INTERN".equals(e.getSystemRole())
                                && !"HR_ADMIN".equals(e.getSystemRole()))
                        .toList());

        return "shifts/index";
    }

@GetMapping("/my-shifts")
    public String myShifts(@AuthenticationPrincipal AuthenticatedUser principal, Model model) {
        String role  = principal.getSystemRole();
        Long   empId = principal.getEmployeeId();

        if ("HR_ADMIN".equals(role)) return "redirect:/shifts";

        Long deptId = deptIdOf(empId);
        LocalDate today = LocalDate.now();
        List<ShiftAssignment> assignments = shiftService.getAssignmentsByRole(role, empId, deptId);

        model.addAttribute("todayShift",
                assignments.stream()
                        .filter(sa -> sa.getShiftDate().equals(today) && sa.getEmployee().getId().equals(empId))
                        .findFirst().orElse(null));

        model.addAttribute("myUpcoming",
                assignments.stream()
                        .filter(sa -> sa.getShiftDate().isAfter(today) && sa.getEmployee().getId().equals(empId))
                        .toList());

        if ("MANAGER".equals(role)) {
            model.addAttribute("teamShifts",
                    assignments.stream()
                            .filter(sa -> !sa.getEmployee().getId().equals(empId))
                            .toList());
        }

        model.addAttribute("isManager", "MANAGER".equals(role));
        return "shifts/my-shifts";
    }

@GetMapping("/create")
    public String createForm(@AuthenticationPrincipal AuthenticatedUser principal, Model model) {
        if (!"HR_ADMIN".equals(principal.getSystemRole())) return "redirect:/shifts";
        model.addAttribute("form", new CreateShiftForm());
        return "shifts/create";
    }

@PostMapping("/create")
    public String create(@Valid @org.springframework.web.bind.annotation.ModelAttribute("form") CreateShiftForm form,
                         BindingResult binding,
                         @AuthenticationPrincipal AuthenticatedUser principal,
                         Model model,
                         RedirectAttributes ra) {
        if (!"HR_ADMIN".equals(principal.getSystemRole())) return "redirect:/shifts";

        if (binding.hasErrors()) return "shifts/create";

        try {
            shiftService.createShiftFromForm(form);
            ra.addFlashAttribute("successMsg", "Vardiya tanımı oluşturuldu.");
            return "redirect:/shifts";
        } catch (BusinessException ex) {
            model.addAttribute("errorMsg", ex.getMessage());
            return "shifts/create";
        }
    }

@PostMapping("/assign")
    public String assign(@Valid @org.springframework.web.bind.annotation.ModelAttribute("assignForm") AssignShiftForm form,
                         BindingResult binding,
                         @AuthenticationPrincipal AuthenticatedUser principal,
                         RedirectAttributes ra) {
        if (!"HR_ADMIN".equals(principal.getSystemRole())) return "redirect:/shifts";

        if (binding.hasErrors()) {
            ra.addFlashAttribute("errorMsg", "Lütfen tüm alanları doldurun.");
            return "redirect:/shifts";
        }

        try {
            shiftService.assignShiftFromForm(form);
            ra.addFlashAttribute("successMsg", "Vardiya başarıyla atandı.");
        } catch (BusinessException ex) {
            ra.addFlashAttribute("errorMsg", ex.getMessage());
        }
        return "redirect:/shifts";
    }

private Long deptIdOf(Long empId) {
        if (empId == null) return null;
        return employeeRepository.findById(empId)
                .map(e -> e.getDepartment() != null ? e.getDepartment().getId() : null)
                .orElse(null);
    }
}
