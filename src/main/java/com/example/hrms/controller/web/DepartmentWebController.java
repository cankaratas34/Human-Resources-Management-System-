package com.example.hrms.controller.web;

import com.example.hrms.common.dto.ServiceResponse;
import com.example.hrms.dto.DepartmentDto;
import com.example.hrms.repository.EmployeeRepository;
import com.example.hrms.security.AuthUtils;
import com.example.hrms.security.AuthenticatedUser;
import com.example.hrms.service.IDepartmentService;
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
@RequestMapping("/departments")
@RequiredArgsConstructor
public class DepartmentWebController {

	private final IDepartmentService departmentService;
	private final EmployeeRepository employeeRepository;

	@GetMapping("/{id}")
	public String detail(@PathVariable Long id,
			@AuthenticationPrincipal AuthenticatedUser principal,
			Model model) {
		ServiceResponse<DepartmentDto> deptResponse = departmentService.getById(id);
		if (!deptResponse.isSuccessful()) {
			return "redirect:/departments";
		}
		boolean isHrPrivileged = AuthUtils.isHrPrivileged(principal);
		var allEmployees = employeeRepository.findByDepartment_Id(id);
		String hrAdminName = allEmployees.stream()
				.filter(e -> "HR_ADMIN".equals(e.getSystemRole()))
				.map(e -> e.getFirstName() + " " + e.getLastName())
				.findFirst().orElse("—");
		var employees = allEmployees.stream()
				.filter(e -> !"HR_ADMIN".equals(e.getSystemRole()))
				.filter(e -> isHrPrivileged || e.isActive())
				.toList();
		long activeCount = employees.stream().filter(com.example.hrms.entity.Employee::isActive).count();
		String managerName = employees.stream()
				.filter(e -> {
					String r = e.getSystemRole();
					return "MANAGER".equals(r) || "HR_MANAGER".equals(r);
				})
				.map(e -> e.getFirstName() + " " + e.getLastName())
				.findFirst().orElse("—");
		model.addAttribute("department", deptResponse.getEntity());
		model.addAttribute("employees", employees);
		model.addAttribute("activeCount", activeCount);
		model.addAttribute("managerName", managerName);
		model.addAttribute("hrAdminName", hrAdminName);
		Long currentDeptId = employeeRepository.findById(principal.getEmployeeId())
				.map(e -> e.getDepartment() != null ? e.getDepartment().getId() : null)
				.orElse(null);
		model.addAttribute("isHrPrivileged", isHrPrivileged);
		model.addAttribute("currentEmployeeId", principal.getEmployeeId());
		model.addAttribute("currentDepartmentId", currentDeptId);
		return "departments/detail";
	}

	@GetMapping
	public String list(@AuthenticationPrincipal AuthenticatedUser principal,
			@RequestParam(defaultValue = "0") int page,
			@RequestParam(defaultValue = "10") int size,
			@RequestParam(required = false) String keyword,
			@RequestParam(required = false) Long editId,
			Model model) {
		log.info("Departman web listesi | sayfa={}, boyut={}, düzenlenecekId={}", page, size, editId);
		Pageable pageable = PageRequest.of(page, size, Sort.by("code"));
		ServiceResponse<DepartmentDto> listResponse = departmentService.findPage(pageable, keyword);
		model.addAttribute("response", listResponse);
		model.addAttribute("keyword", keyword != null ? keyword : "");
		model.addAttribute("pageSize", size);
		model.addAttribute("isHrDirector", AuthUtils.isHrDirector(principal));
		model.addAttribute("isHrPrivileged", AuthUtils.isHrPrivileged(principal));

		DepartmentDto form;
		if (editId != null) {
			ServiceResponse<DepartmentDto> one = departmentService.getById(editId);
			form = one.isSuccessful() && one.getEntity() != null ? one.getEntity() : DepartmentDto.builder().build();
		}
		else {
			form = DepartmentDto.builder().build();
		}
		model.addAttribute("departmentForm", form);
		return "departments/list";
	}

	@PostMapping("/save")
	public String save(@Valid @ModelAttribute("departmentForm") DepartmentDto dto,
			BindingResult bindingResult,
			@RequestParam(defaultValue = "0") int page,
			@RequestParam(defaultValue = "10") int size,
			@RequestParam(required = false) String keyword,
			Model model,
			RedirectAttributes redirectAttributes) {
		log.info("Departman form kaydı | id={}", dto.getId());
		if (bindingResult.hasErrors()) {
			Pageable pageable = PageRequest.of(page, size, Sort.by("code"));
			ServiceResponse<DepartmentDto> listResponse = departmentService.findPage(pageable, keyword);
			model.addAttribute("response", listResponse);
			model.addAttribute("keyword", keyword != null ? keyword : "");
			model.addAttribute("pageSize", size);
			model.addAttribute("departmentForm", dto);
			return "departments/list";
		}
		ServiceResponse<DepartmentDto> result = dto.getId() == null
				? departmentService.create(dto)
				: departmentService.update(dto.getId(), dto);
		redirectAttributes.addFlashAttribute("infoMessage", result.getMessage());
		redirectAttributes.addFlashAttribute("alertSuccess", result.isSuccessful());
		return "redirect:/departments?page=" + page + "&size=" + size + "&keyword=" + encoded(keyword);
	}

	@PostMapping("/toggle/{id}")
	public String toggle(@PathVariable Long id, RedirectAttributes redirectAttributes) {
		log.info("Departman aktiflik değiştirme | id={}", id);
		ServiceResponse<DepartmentDto> result = departmentService.toggleActive(id);
		redirectAttributes.addFlashAttribute("infoMessage", result.getMessage());
		redirectAttributes.addFlashAttribute("alertSuccess", result.isSuccessful());
		return "redirect:/departments";
	}

	private static String encoded(String keyword) {
		if (keyword == null || keyword.isBlank()) {
			return "";
		}
		return java.net.URLEncoder.encode(keyword, java.nio.charset.StandardCharsets.UTF_8);
	}
}
