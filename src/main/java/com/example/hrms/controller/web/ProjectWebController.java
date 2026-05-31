package com.example.hrms.controller.web;

import com.example.hrms.dto.CreateTodoForm;
import com.example.hrms.entity.Employee;
import com.example.hrms.entity.Project;
import com.example.hrms.entity.ProjectMember;
import com.example.hrms.exception.BusinessException;
import com.example.hrms.dto.CreateProjectForm;
import com.example.hrms.repository.DepartmentRepository;
import com.example.hrms.repository.EmployeeRepository;
import com.example.hrms.security.AuthenticatedUser;
import com.example.hrms.service.IProjectService;
import com.example.hrms.service.IProjectTodoService;
import jakarta.persistence.EntityNotFoundException;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Slf4j
@Controller
@RequestMapping("/projects")
@RequiredArgsConstructor
public class ProjectWebController {

    private final IProjectService projectService;
    private final IProjectTodoService todoService;
    private final EmployeeRepository employeeRepository;
    private final DepartmentRepository departmentRepository;

@GetMapping
    public String list(@AuthenticationPrincipal AuthenticatedUser principal, Model model,
                       @RequestParam(required = false) String keyword,
                       @RequestParam(required = false) String statusFilter) {
        String role = principal.getSystemRole();
        Long empId = principal.getEmployeeId();
        Long deptId = resolveDeptId(empId, role);

        var projects = projectService.getProjectsForRole(role, empId, deptId).stream()
                .filter(p -> keyword == null || keyword.isBlank() || p.getName() == null ||
                        p.getName().toLowerCase().contains(keyword.toLowerCase()))
                .filter(p -> statusFilter == null || statusFilter.isBlank() ||
                        statusFilter.equalsIgnoreCase(p.getStatus()))
                .toList();

        model.addAttribute("projects",     projects);
        model.addAttribute("canCreate",    List.of("HR_ADMIN", "HR_MANAGER", "MANAGER").contains(role));
        model.addAttribute("keyword",      keyword);
        model.addAttribute("statusFilter", statusFilter);
        return "projects/list";
    }

@GetMapping("/create")
    public String createForm(@AuthenticationPrincipal AuthenticatedUser principal, Model model) {
        String role = principal.getSystemRole();
        if (!List.of("HR_ADMIN", "HR_MANAGER", "MANAGER").contains(role)) {
            return "redirect:/projects";
        }
        model.addAttribute("form", new CreateProjectForm());
        if ("MANAGER".equals(role)) {
            employeeRepository.findById(principal.getEmployeeId())
                    .ifPresent(e -> model.addAttribute("lockedDepartment", e.getDepartment()));
        } else {
            model.addAttribute("departments", departmentRepository.findAll());
        }
        return "projects/create";
    }

    @PostMapping("/create")
    public String create(@Valid @ModelAttribute("form") CreateProjectForm form,
                         BindingResult binding,
                         @AuthenticationPrincipal AuthenticatedUser principal,
                         Model model,
                         RedirectAttributes ra) {
        String role = principal.getSystemRole();
        if (!List.of("HR_ADMIN", "HR_MANAGER", "MANAGER").contains(role)) {
            return "redirect:/projects";
        }
        if (binding.hasErrors()) {
            if ("MANAGER".equals(role)) {
                employeeRepository.findById(principal.getEmployeeId())
                        .ifPresent(e -> model.addAttribute("lockedDepartment", e.getDepartment()));
            } else {
                model.addAttribute("departments", departmentRepository.findAll());
            }
            return "projects/create";
        }
        try {
            projectService.createFromForm(form, principal.getEmployeeId(), role);
            ra.addFlashAttribute("successMsg", "Proje başarıyla oluşturuldu.");
            return "redirect:/projects";
        } catch (BusinessException ex) {
            model.addAttribute("errorMsg", ex.getMessage());
            if ("MANAGER".equals(role)) {
                employeeRepository.findById(principal.getEmployeeId())
                        .ifPresent(e -> model.addAttribute("lockedDepartment", e.getDepartment()));
            } else {
                model.addAttribute("departments", departmentRepository.findAll());
            }
            return "projects/create";
        }
    }

@GetMapping("/{id}")
    public String details(@PathVariable Long id,
                          @AuthenticationPrincipal AuthenticatedUser principal,
                          Model model) {
        String role = principal.getSystemRole();
        Long empId = principal.getEmployeeId();

        Project project = projectService.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Proje bulunamadı: " + id));

        boolean canManage = projectService.canManageProject(role, empId, project);
        boolean endDatePast = project.getEndDate().isBefore(LocalDate.now());
        String statusLower = project.getStatus() != null ? project.getStatus().toLowerCase() : "";
        boolean isActiveOrPending = !List.of("completed", "cancelled").contains(statusLower);
        boolean canExtend = List.of("active", "in_progress", "completed").contains(statusLower);
        long leaderCount = project.getMembers().stream()
                .filter(m -> "Ekip Lideri".equals(m.getRoleInProject()))
                .count();

        model.addAttribute("project", project);
        model.addAttribute("projectStatusLower", statusLower);
        model.addAttribute("canManage", canManage);
        model.addAttribute("endDatePast", endDatePast);
        model.addAttribute("isActiveOrPending", isActiveOrPending);
        model.addAttribute("canExtend", canExtend);
        model.addAttribute("leaderCount", leaderCount);

        if (canManage && isActiveOrPending) {
            Long projectDeptId = project.getDepartment() != null ? project.getDepartment().getId() : null;
            boolean hasLeader = leaderCount > 0;

            List<Employee> deptEmployees;
            if ("HR_MANAGER".equals(role)) {
                deptEmployees = employeeRepository.findByActiveTrueOrderByLastNameAscFirstNameAsc();
            } else {
                deptEmployees = projectDeptId != null
                        ? employeeRepository.findByDepartment_Id(projectDeptId)
                        : employeeRepository.findByActiveTrueOrderByLastNameAscFirstNameAsc();
                if ("MANAGER".equals(role)) {
                    Set<Long> subordinateIds = employeeRepository.findByManager_Id(empId)
                            .stream().map(Employee::getId).collect(Collectors.toSet());
                    deptEmployees = deptEmployees.stream()
                            .filter(e -> subordinateIds.contains(e.getId()))
                            .collect(Collectors.toList());
                }
            }

            Set<Long> alreadyIn = project.getMembers().stream()
                    .map(pm -> pm.getEmployee().getId())
                    .collect(Collectors.toSet());

            model.addAttribute("availableEmployees", deptEmployees.stream()
                    .filter(e -> {
                        if (!e.isActive()) return false;
                        if (alreadyIn.contains(e.getId())) return false;
                        if ("HR_ADMIN".equals(e.getUser().getRole())) return false;
                        if (hasLeader && List.of("MANAGER", "HR_MANAGER").contains(e.getUser().getRole())) return false;
                        return true;
                    })
                    .collect(Collectors.toList()));
        }

        model.addAttribute("todos", todoService.getTodosForProject(id, empId));
        model.addAttribute("progress", todoService.getProgressCounts(id));
        model.addAttribute("todoForm", new CreateTodoForm());

        boolean canCreateTodo = "MANAGER".equals(role) && canManage;
        model.addAttribute("canCreateTodo", canCreateTodo);

        if (canCreateTodo) {
            List<Employee> assignable = project.getMembers().stream()
                    .map(ProjectMember::getEmployee)
                    .filter(Employee::isActive)
                    .collect(Collectors.toList());
            model.addAttribute("todoAssignableMembers", assignable);
        }

        return "projects/details";
    }

@PostMapping("/{projectId}/todos/add")
    public String addTodo(@PathVariable Long projectId,
                          @Valid @ModelAttribute("todoForm") CreateTodoForm form,
                          BindingResult binding,
                          @AuthenticationPrincipal AuthenticatedUser principal,
                          RedirectAttributes ra) {
        if (binding.hasErrors()) {
            String firstError = binding.getAllErrors().get(0).getDefaultMessage();
            ra.addFlashAttribute("todoErrorMsg", firstError);
            return "redirect:/projects/" + projectId;
        }
        try {
            todoService.createTodo(projectId, form, principal.getEmployeeId());
            ra.addFlashAttribute("successMsg", "Görev başarıyla oluşturuldu.");
        } catch (BusinessException | EntityNotFoundException ex) {
            ra.addFlashAttribute("todoErrorMsg", ex.getMessage());
        }
        return "redirect:/projects/" + projectId;
    }

@PostMapping("/{projectId}/todos/{todoId}/status")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> updateTodoStatus(
            @PathVariable Long projectId,
            @PathVariable Long todoId,
            @RequestParam String status,
            @AuthenticationPrincipal AuthenticatedUser principal) {
        Map<String, Object> result = new HashMap<>();
        try {
            todoService.updateStatus(projectId, todoId, status, principal.getEmployeeId());
            Map<String, Long> progress = todoService.getProgressCounts(projectId);
            result.put("success", true);
            result.put("completed", progress.get("completed"));
            result.put("failed", progress.get("failed"));
            result.put("pending", progress.get("pending"));
            result.put("total", progress.get("total"));
            return ResponseEntity.ok(result);
        } catch (BusinessException | EntityNotFoundException ex) {
            result.put("success", false);
            result.put("error", ex.getMessage());
            return ResponseEntity.badRequest().body(result);
        }
    }

@PostMapping("/{id}/status")
    public String updateStatus(@PathVariable Long id,
                               @RequestParam String status,
                               @RequestParam(required = false) String newEndDate,
                               @AuthenticationPrincipal AuthenticatedUser principal,
                               RedirectAttributes ra) {
        if (!"HR_ADMIN".equals(principal.getSystemRole())) return "redirect:/projects/" + id;

        try {
            LocalDate parsedDate = (newEndDate != null && !newEndDate.isBlank())
                    ? LocalDate.parse(newEndDate) : null;
            projectService.changeProjectStatus(id, status, parsedDate);
            ra.addFlashAttribute("successMsg", "Proje durumu güncellendi.");
        } catch (BusinessException ex) {
            ra.addFlashAttribute("errorMsg", ex.getMessage());
            if ("END_DATE_REQUIRED".equals(ex.getMessage())) {
                ra.addFlashAttribute("pendingStatus", status);
            }
        }
        return "redirect:/projects/" + id;
    }

@PostMapping("/{id}/extend")
    public String extendDeadline(@PathVariable Long id,
                                 @RequestParam String newEndDate,
                                 @AuthenticationPrincipal AuthenticatedUser principal,
                                 RedirectAttributes ra) {
        if (!"HR_ADMIN".equals(principal.getSystemRole())) return "redirect:/projects/" + id;

        try {
            projectService.extendProjectDeadline(id, LocalDate.parse(newEndDate));
            ra.addFlashAttribute("successMsg", "Son tarih uzatıldı ve ekip üyeleri bildirildi.");
        } catch (BusinessException ex) {
            ra.addFlashAttribute("errorMsg", ex.getMessage());
        }
        return "redirect:/projects/" + id;
    }

@PostMapping("/{projectId}/members/add")
    public String addMember(@PathVariable Long projectId,
                            @RequestParam Long employeeId,
                            @AuthenticationPrincipal AuthenticatedUser principal,
                            RedirectAttributes ra) {
        try {
            projectService.addMemberWithAuth(projectId, employeeId,
                    principal.getSystemRole(), principal.getEmployeeId());
            ra.addFlashAttribute("successMsg", "Üye projeye eklendi.");
        } catch (BusinessException ex) {
            ra.addFlashAttribute("errorMsg", ex.getMessage());
        }
        return "redirect:/projects/" + projectId;
    }

@PostMapping("/{projectId}/members/remove")
    public String removeMember(@PathVariable Long projectId,
                               @RequestParam Long employeeId,
                               @AuthenticationPrincipal AuthenticatedUser principal,
                               RedirectAttributes ra) {
        try {
            projectService.removeMemberWithAuth(projectId, employeeId,
                    principal.getSystemRole(), principal.getEmployeeId());
            ra.addFlashAttribute("successMsg", "Üye projeden çıkarıldı.");
        } catch (BusinessException ex) {
            ra.addFlashAttribute("errorMsg", ex.getMessage());
        }
        return "redirect:/projects/" + projectId;
    }

private Long resolveDeptId(Long empId, String role) {
        if (List.of("HR_ADMIN", "HR_MANAGER").contains(role)) return null;
        return employeeRepository.findById(empId)
                .map(e -> e.getDepartment().getId())
                .orElse(null);
    }

}
