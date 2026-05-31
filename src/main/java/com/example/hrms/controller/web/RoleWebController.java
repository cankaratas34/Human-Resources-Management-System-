package com.example.hrms.controller.web;

import com.example.hrms.entity.Role;
import com.example.hrms.repository.DepartmentRepository;
import com.example.hrms.repository.RoleRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;

@Slf4j
@Controller
@RequestMapping("/roles")
@RequiredArgsConstructor
public class RoleWebController {

    private final RoleRepository roleRepository;
    private final DepartmentRepository departmentRepository;

    @GetMapping
    public String list(@RequestParam(required = false) Long editId,
                       @RequestParam(required = false) String keyword,
                       @RequestParam(required = false) Long deptFilter,
                       Model model) {
        log.debug("Rol listesi görüntüleniyor.");
        var roles = roleRepository.findAll().stream()
                .filter(r -> keyword == null || keyword.isBlank() || r.getTitle() == null ||
                        r.getTitle().toLowerCase().contains(keyword.toLowerCase()))
                .filter(r -> deptFilter == null ||
                        (r.getDepartment() != null && r.getDepartment().getId().equals(deptFilter)))
                .toList();
        model.addAttribute("roles", roles);
        model.addAttribute("departmentChoices", departmentRepository.findAll());
        model.addAttribute("keyword",    keyword);
        model.addAttribute("deptFilter", deptFilter);
        Role form = (editId != null)
                ? roleRepository.findById(editId).orElseGet(Role::new)
                : new Role();
        model.addAttribute("roleForm", form);
        return "roles/list";
    }

    @PostMapping("/save")
    public String save(@RequestParam(required = false) Long id,
                       @RequestParam String title,
                       @RequestParam(required = false) Long departmentId,
                       @RequestParam(required = false) BigDecimal baseSalaryMin,
                       @RequestParam(required = false) BigDecimal baseSalaryMax,
                       @RequestParam(required = false) String jobDescription,
                       RedirectAttributes ra) {
        boolean isIntern = title != null && title.toLowerCase().contains("stajyer");
        boolean hasSalary = (baseSalaryMin != null && baseSalaryMin.compareTo(java.math.BigDecimal.ZERO) > 0)
                         || (baseSalaryMax != null && baseSalaryMax.compareTo(java.math.BigDecimal.ZERO) > 0);
        if (isIntern && hasSalary) {
            ra.addFlashAttribute("infoMessage", "Biz stajyerlere ücret ödemeyen bir firmayız.");
            ra.addFlashAttribute("alertSuccess", false);
            return "redirect:/roles";
        }

        Role role = (id != null) ? roleRepository.findById(id).orElseGet(Role::new) : new Role();
        role.setTitle(title);
        if (departmentId != null) {
            departmentRepository.findById(departmentId).ifPresent(role::setDepartment);
        } else {
            role.setDepartment(null);
        }
        role.setBaseSalaryMin(isIntern ? java.math.BigDecimal.ZERO : baseSalaryMin);
        role.setBaseSalaryMax(isIntern ? java.math.BigDecimal.ZERO : baseSalaryMax);
        role.setJobDescription(jobDescription);
        roleRepository.save(role);
        ra.addFlashAttribute("infoMessage", "Rol kaydedildi.");
        ra.addFlashAttribute("alertSuccess", true);
        return "redirect:/roles";
    }

    @PostMapping("/delete/{id}")
    public String delete(@PathVariable Long id, RedirectAttributes ra) {
        roleRepository.deleteById(id);
        ra.addFlashAttribute("infoMessage", "Rol silindi.");
        ra.addFlashAttribute("alertSuccess", true);
        return "redirect:/roles";
    }
}
