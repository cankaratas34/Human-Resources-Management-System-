package com.example.hrms.controller.web;

import com.example.hrms.common.dto.ServiceResponse;
import com.example.hrms.dto.DepartmentDto;
import com.example.hrms.dto.EmployeeDto;
import com.example.hrms.repository.EmployeeRepository;
import com.example.hrms.repository.RoleRepository;
import com.example.hrms.security.AuthUtils;
import com.example.hrms.security.AuthenticatedUser;
import com.example.hrms.service.IDepartmentService;
import com.example.hrms.service.IEmployeeService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Slf4j
@Controller
@RequestMapping("/employees")
@RequiredArgsConstructor
public class EmployeeWebController {

    private final IEmployeeService employeeService;
    private final IDepartmentService departmentService;
    private final EmployeeRepository employeeRepository;
    private final RoleRepository roleRepository;

    @GetMapping
    public String list(@RequestParam(required = false) String keyword,
            @RequestParam(required = false) Long editId,
            @AuthenticationPrincipal AuthenticatedUser principal,
            Model model) {
        boolean isHrDirector = AuthUtils.isHrDirector(principal);
        boolean isHrPrivileged = AuthUtils.isHrPrivileged(principal);
        String excludeRole = isHrDirector ? "HR_ADMIN" : null;

        Pageable pageable = PageRequest.of(0, 10_000, Sort.by("lastName", "firstName"));
        ServiceResponse<EmployeeDto> listResponse = employeeService.findPage(pageable, keyword, excludeRole, !isHrPrivileged);
        ServiceResponse<DepartmentDto> departments = departmentService.listAllOrderedByCode();

        model.addAttribute("response", listResponse);
        model.addAttribute("departmentChoices", departments.getList());
        model.addAttribute("managerChoices", employeeRepository.findByActiveTrueOrderByLastNameAscFirstNameAsc());
        model.addAttribute("roleChoices", roleRepository.findByActiveTrue());
        model.addAttribute("keyword", keyword != null ? keyword : "");
        Long currentDeptId = employeeRepository.findById(principal.getEmployeeId())
                .map(e -> e.getDepartment() != null ? e.getDepartment().getId() : null)
                .orElse(null);
        model.addAttribute("isHrDirector", isHrDirector);
        model.addAttribute("isHrPrivileged", isHrPrivileged);
        model.addAttribute("currentEmployeeId", principal.getEmployeeId());
        model.addAttribute("currentDepartmentId", currentDeptId);

        EmployeeDto form;
        if (editId != null) {
            if (isHrDirector) {
                employeeRepository.findById(editId).ifPresent(emp -> {
                    if ("HR_ADMIN".equals(emp.getSystemRole()) || "HR_MANAGER".equals(emp.getSystemRole())) {
                    }
                });
                boolean isHrEmployee = employeeRepository.findById(editId)
                        .map(e -> "HR_ADMIN".equals(e.getSystemRole()) || "HR_MANAGER".equals(e.getSystemRole())).orElse(false);
                if (isHrEmployee) {
                    model.addAttribute("infoMessage", "HR çalışanları düzenleyemezsiniz.");
                    model.addAttribute("alertSuccess", false);
                    form = EmployeeDto.builder().build();
                } else {
                    ServiceResponse<EmployeeDto> one = employeeService.getById(editId);
                    form = one.isSuccessful() && one.getEntity() != null ? one.getEntity() : EmployeeDto.builder().build();
                }
            } else {
                ServiceResponse<EmployeeDto> one = employeeService.getById(editId);
                form = one.isSuccessful() && one.getEntity() != null ? one.getEntity() : EmployeeDto.builder().build();
            }
        } else {
            form = EmployeeDto.builder().build();
        }
        model.addAttribute("employeeForm", form);
        return "employees/list";
    }

    @GetMapping("/{id}")
    public String profile(@PathVariable Long id,
                          @AuthenticationPrincipal AuthenticatedUser principal,
                          RedirectAttributes ra) {
        if ("HR_ADMIN".equals(principal.getSystemRole())) {
            return "redirect:/employees?editId=" + id;
        }
        return "redirect:/employees";
    }

    @PostMapping("/save")
    public String save(@Valid @ModelAttribute("employeeForm") EmployeeDto dto,
            BindingResult bindingResult,
            @RequestParam(required = false) String keyword,
            @AuthenticationPrincipal AuthenticatedUser principal,
            Model model,
            RedirectAttributes redirectAttributes) {
        boolean isHrDirector = AuthUtils.isHrDirector(principal);

        if (isHrDirector && ("HR_ADMIN".equals(dto.getSystemRole()) || "HR_MANAGER".equals(dto.getSystemRole()))) {
            redirectAttributes.addFlashAttribute("infoMessage", "HR çalışanları üzerinde işlem yapamazsınız.");
            redirectAttributes.addFlashAttribute("alertSuccess", false);
            return "redirect:/employees";
        }

        if (bindingResult.hasErrors()) {
            boolean isHrPrivilegedSave = AuthUtils.isHrPrivileged(principal);
            Pageable pageable = PageRequest.of(0, 10_000, Sort.by("lastName", "firstName"));
            ServiceResponse<EmployeeDto> listResponse = employeeService.findPage(pageable, keyword, isHrDirector ? "HR_ADMIN" : null, !isHrPrivilegedSave);
            ServiceResponse<DepartmentDto> departments = departmentService.listAllOrderedByCode();
            model.addAttribute("response", listResponse);
            model.addAttribute("departmentChoices", departments.getList());
            model.addAttribute("managerChoices", employeeRepository.findByActiveTrueOrderByLastNameAscFirstNameAsc());
            model.addAttribute("roleChoices", roleRepository.findByActiveTrue());
            model.addAttribute("keyword", keyword != null ? keyword : "");
            Long currentDeptIdSave = employeeRepository.findById(principal.getEmployeeId())
                    .map(e -> e.getDepartment() != null ? e.getDepartment().getId() : null)
                    .orElse(null);
            model.addAttribute("isHrDirector", isHrDirector);
            model.addAttribute("isHrPrivileged", isHrPrivilegedSave);
            model.addAttribute("currentEmployeeId", principal.getEmployeeId());
            model.addAttribute("currentDepartmentId", currentDeptIdSave);
            model.addAttribute("employeeForm", dto);
            return "employees/list";
        }
        ServiceResponse<EmployeeDto> result = dto.getId() == null
                ? employeeService.create(dto)
                : employeeService.update(dto.getId(), dto);
        redirectAttributes.addFlashAttribute("infoMessage", result.getMessage());
        redirectAttributes.addFlashAttribute("alertSuccess", result.isSuccessful());
        return "redirect:/employees?keyword=" + encoded(keyword);
    }

    @PostMapping("/{id}/send-temp-code")
    public String sendTempCode(@PathVariable Long id,
            @AuthenticationPrincipal AuthenticatedUser principal,
            RedirectAttributes redirectAttributes) {
        if (!"HR_ADMIN".equals(principal.getSystemRole())) {
            redirectAttributes.addFlashAttribute("infoMessage", "Bu işlem için yetkiniz yok.");
            redirectAttributes.addFlashAttribute("alertSuccess", false);
            return "redirect:/employees";
        }
        employeeRepository.findById(id).ifPresentOrElse(emp -> {
            String phone = emp.getPhone() != null ? emp.getPhone() : "kayıtlı numara";
            redirectAttributes.addFlashAttribute("infoMessage",
                    "Geçici şifre (" + phone + ") telefon numarasına gönderildi.");
            redirectAttributes.addFlashAttribute("alertSuccess", true);
        }, () -> {
            redirectAttributes.addFlashAttribute("infoMessage", "Çalışan bulunamadı.");
            redirectAttributes.addFlashAttribute("alertSuccess", false);
        });
        return "redirect:/employees";
    }

    @PostMapping("/toggle/{id}")
    public String toggle(@PathVariable Long id,
            @AuthenticationPrincipal AuthenticatedUser principal,
            RedirectAttributes redirectAttributes) {
        boolean isHrDirector = AuthUtils.isHrDirector(principal);
        if (isHrDirector) {
            boolean isHrEmployee = employeeRepository.findById(id)
                    .map(e -> "HR_ADMIN".equals(e.getSystemRole()) || "HR_MANAGER".equals(e.getSystemRole())).orElse(false);
            if (isHrEmployee) {
                redirectAttributes.addFlashAttribute("infoMessage", "HR çalışanlarının durumunu değiştiremezsiniz.");
                redirectAttributes.addFlashAttribute("alertSuccess", false);
                return "redirect:/employees";
            }
        }
        ServiceResponse<EmployeeDto> result = employeeService.toggleActive(id);
        redirectAttributes.addFlashAttribute("infoMessage", result.getMessage());
        redirectAttributes.addFlashAttribute("alertSuccess", result.isSuccessful());
        return "redirect:/employees";
    }

    private static String encoded(String keyword) {
        if (keyword == null || keyword.isBlank()) return "";
        return java.net.URLEncoder.encode(keyword, java.nio.charset.StandardCharsets.UTF_8);
    }
}
