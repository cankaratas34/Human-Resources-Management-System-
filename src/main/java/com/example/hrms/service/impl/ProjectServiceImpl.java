package com.example.hrms.service.impl;

import com.example.hrms.common.dto.PaginationMeta;
import com.example.hrms.common.dto.ServiceResponse;
import com.example.hrms.dto.CreateProjectForm;
import com.example.hrms.dto.ProjectDto;
import com.example.hrms.dto.ProjectMemberDto;
import com.example.hrms.entity.*;
import com.example.hrms.exception.BusinessException;
import com.example.hrms.repository.*;
import com.example.hrms.service.IProjectService;
import com.example.hrms.specification.ProjectSpecification;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Optional;

@Slf4j
@Service
@Transactional
@RequiredArgsConstructor
public class ProjectServiceImpl implements IProjectService {

    private final ProjectRepository projectRepository;
    private final ProjectMemberRepository projectMemberRepository;
    private final EmployeeRepository employeeRepository;
    private final DepartmentRepository departmentRepository;
    private final AuditLogRepository auditLogRepository;
    private final ManagerNotificationRepository notificationRepository;

@Override
    public Project save(Project project) {
        log.info("Proje kaydediliyor: {}", project.getTitle());
        return projectRepository.save(project);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Project> getAll() {
        return projectRepository.findAll();
    }

    @Override
    @Transactional(readOnly = true)
    public List<Project> getActive() {
        return projectRepository.findByStatus("active");
    }

    @Override
    @Transactional(readOnly = true)
    public List<Project> getByDepartment(Long departmentId) {
        return projectRepository.findByDepartmentId(departmentId);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Project> findById(Long id) {
        return projectRepository.findById(id);
    }

    @Override
    public void updateStatus(Long projectId, String status) {
        Project project = projectRepository.findById(projectId)
                .orElseThrow(() -> new EntityNotFoundException("Proje bulunamadı: " + projectId));
        project.setStatus(status);
        projectRepository.save(project);
        log.info("Proje durumu güncellendi | id={}, durum={}", projectId, status);
    }

    @Override
    public ProjectMember addMember(Long projectId, Long employeeId, String assignedRole) {
        Project project = projectRepository.findById(projectId)
                .orElseThrow(() -> new EntityNotFoundException("Proje bulunamadı: " + projectId));
        Employee employee = employeeRepository.findById(employeeId)
                .orElseThrow(() -> new EntityNotFoundException("Çalışan bulunamadı: " + employeeId));
        projectMemberRepository.findByProjectIdAndEmployeeId(projectId, employeeId).ifPresent(m -> {
            throw new IllegalArgumentException("Çalışan zaten bu projenin üyesi.");
        });
        ProjectMember member = ProjectMember.builder()
                .project(project).employee(employee)
                .roleInProject(assignedRole != null && !assignedRole.isBlank() ? assignedRole : "Üye")
                .build();
        log.info("Proje üyesi eklendi | proje={}, çalışan={}", projectId, employeeId);
        return projectMemberRepository.save(member);
    }

    @Override
    public void removeMember(Long projectId, Long employeeId) {
        projectMemberRepository.deleteByProjectIdAndEmployeeId(projectId, employeeId);
        log.info("Proje üyesi kaldırıldı | proje={}, çalışan={}", projectId, employeeId);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProjectMember> getMembers(Long projectId) {
        return projectMemberRepository.findByProjectId(projectId);
    }

    @Override
    @Transactional(readOnly = true)
    public ServiceResponse<ProjectDto> findPage(String keyword, String status, Pageable pageable) {
        Specification<Project> spec = ProjectSpecification.forPage(keyword, status);
        Page<Project> pg = projectRepository.findAll(spec, pageable);
        PaginationMeta meta = PaginationMeta.builder()
                .page(pg.getNumber()).size(pg.getSize())
                .totalElements(pg.getTotalElements()).totalPages(pg.getTotalPages()).build();
        return ServiceResponse.successList(pg.map(this::toDto).getContent(), meta);
    }

    @Override
    public ServiceResponse<ProjectDto> createProject(ProjectDto dto) {
        Project.ProjectBuilder builder = Project.builder()
                .name(dto.getTitle())
                .description(dto.getDescription())
                .startDate(dto.getStartDate())
                .endDate(dto.getDeadline())
                .status(dto.getStatus() != null ? dto.getStatus() : "pending")
                .active(true);
        if (dto.getDepartmentId() != null) {
            Department dept = departmentRepository.findById(dto.getDepartmentId())
                    .orElseThrow(() -> new EntityNotFoundException("Departman bulunamadı: " + dto.getDepartmentId()));
            builder.department(dept);
        }
        Project saved = save(builder.build());
        return ServiceResponse.successEntity(toDto(saved));
    }

    @Override
    public ServiceResponse<ProjectDto> updateProject(Long id, ProjectDto dto) {
        Project project = projectRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Proje bulunamadı: " + id));
        project.setTitle(dto.getTitle());
        project.setDescription(dto.getDescription());
        project.setStartDate(dto.getStartDate());
        project.setDeadline(dto.getDeadline());
        if (dto.getStatus() != null) project.setStatus(dto.getStatus());
        if (dto.getDepartmentId() != null) {
            Department dept = departmentRepository.findById(dto.getDepartmentId())
                    .orElseThrow(() -> new EntityNotFoundException("Departman bulunamadı: " + dto.getDepartmentId()));
            project.setDepartment(dept);
        }
        Project saved = projectRepository.save(project);
        log.info("Proje güncellendi | id={}", id);
        return ServiceResponse.successEntity(toDto(saved));
    }

    @Override
    @Transactional(readOnly = true)
    public ServiceResponse<ProjectMemberDto> getProjectMembers(Long projectId) {
        List<ProjectMemberDto> members = projectMemberRepository.findByProjectId(projectId)
                .stream().map(this::toMemberDto).toList();
        return ServiceResponse.successList(members);
    }

    @Override
    public ServiceResponse<ProjectMemberDto> addProjectMember(Long projectId, ProjectMemberDto dto) {
        ProjectMember member = addMember(projectId, dto.getEmployeeId(), dto.getAssignedRole());
        return ServiceResponse.successEntity(toMemberDto(member));
    }

    @Override
    public ServiceResponse<ProjectMemberDto> removeProjectMember(Long projectId, Long employeeId) {
        removeMember(projectId, employeeId);
        return ServiceResponse.successMessage("Üye projeden kaldırıldı.");
    }

    @Override
    public ServiceResponse<ProjectDto> toggleActive(Long id) {
        Project project = projectRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Proje bulunamadı: " + id));
        project.setActive(!project.isActive());
        projectRepository.save(project);
        String msg = project.isActive() ? "Proje aktifleştirildi." : "Proje pasifleştirildi.";
        log.info("{} | id={}", msg, id);
        return ServiceResponse.successMessage(msg);
    }

@Override
    public List<Project> getProjectsForRole(String role, Long empId, Long deptId) {
        autoExpireProjects();
        return switch (role) {
            case "HR_ADMIN", "HR_MANAGER" -> projectRepository.findAllByOrderByStartDateDesc();
            case "MANAGER" -> deptId != null
                    ? projectRepository.findByDepartmentForManager(deptId)
                    : List.of();
            case "EMPLOYEE" -> deptId != null
                    ? projectRepository.findForEmployee(deptId, empId)
                    : projectRepository.findForIntern(empId);
            case "INTERN" -> projectRepository.findForIntern(empId);
            default -> List.of();
        };
    }

    @Override
    public void createFromForm(CreateProjectForm form, Long actorEmpId, String actorRole) {
        if (form.getStartDate().isBefore(LocalDate.now())) {
            throw new BusinessException("Başlangıç tarihi geçmiş bir tarih olamaz.");
        }
        if (form.getEndDate().isBefore(LocalDate.now())) {
            throw new BusinessException("Bitiş tarihi geçmiş bir tarih olamaz.");
        }
        if (form.getEndDate().isBefore(form.getStartDate())) {
            throw new BusinessException("Bitiş tarihi başlangıç tarihinden önce olamaz.");
        }

        if ("MANAGER".equals(actorRole)) {
            Employee actor = employeeRepository.findById(actorEmpId)
                    .orElseThrow(() -> new EntityNotFoundException("Aktör çalışan bulunamadı."));
            Long actorDeptId = actor.getDepartment().getId();
            if (!actorDeptId.equals(form.getDepartmentId())) {
                throw new BusinessException("Yalnızca kendi departmanınız için proje oluşturabilirsiniz.");
            }
        }

        if (projectRepository.existsByName(form.getName())) {
            throw new BusinessException("'" + form.getName() + "' adında bir proje zaten mevcut.");
        }

        Department dept = departmentRepository.findById(form.getDepartmentId())
                .orElseThrow(() -> new EntityNotFoundException("Departman bulunamadı."));

        Project project = Project.builder()
                .name(form.getName())
                .department(dept)
                .startDate(form.getStartDate())
                .endDate(form.getEndDate())
                .description(form.getDescription())
                .status(form.getStatus() != null ? form.getStatus() : "pending")
                .active(true)
                .build();
        Project saved = projectRepository.save(project);

        employeeRepository.findActiveManagerByDepartment(form.getDepartmentId()).ifPresent(manager -> {
            ProjectMember pm = ProjectMember.builder()
                    .project(saved)
                    .employee(manager)
                    .roleInProject("Ekip Lideri")
                    .build();
            projectMemberRepository.save(pm);
        });

        audit("INSERT", "projects", "Yeni proje: " + form.getName());
        log.info("Proje oluşturuldu: {}", form.getName());
    }

    @Override
    public void changeProjectStatus(Long projectId, String status, LocalDate newEndDate) {
        List<String> allowed = List.of("active", "pending", "completed", "cancelled");
        if (!allowed.contains(status)) {
            throw new BusinessException("Geçersiz durum değeri.");
        }

        Project project = projectRepository.findById(projectId)
                .orElseThrow(() -> new EntityNotFoundException("Proje bulunamadı."));

        String existingStatus = project.getStatus() != null ? project.getStatus().toLowerCase() : "";

        if ("cancelled".equals(existingStatus)) {
            throw new BusinessException("İptal edilmiş bir projenin durumu değiştirilemez.");
        }

        if (List.of("active", "in_progress").contains(existingStatus) && "pending".equals(status)) {
            throw new BusinessException("Aktif bir proje 'Beklemede' durumuna alınamaz.");
        }

        if ("completed".equals(existingStatus) && "pending".equals(status)) {
            throw new BusinessException("Tamamlanmış bir proje 'Beklemede' durumuna alınamaz.");
        }

        if (List.of("active", "pending").contains(status) && project.getEndDate().isBefore(LocalDate.now())) {
            if (newEndDate == null) {
                throw new BusinessException("END_DATE_REQUIRED");
            }
            if (!newEndDate.isAfter(LocalDate.now())) {
                throw new BusinessException("Yeni bitiş tarihi bugünden ileri bir tarih olmalıdır.");
            }
            project.setEndDate(newEndDate);
        }

        project.setStatus(status);

        audit("UPDATE", "projects",
                "Durum güncellendi: " + project.getName() + " → " + status
                + (newEndDate != null ? ", bitiş tarihi: " + newEndDate : ""));
    }

    @Override
    public void extendProjectDeadline(Long projectId, LocalDate newEndDate) {
        Project project = projectRepository.findById(projectId)
                .orElseThrow(() -> new EntityNotFoundException("Proje bulunamadı."));

        String statusLower = project.getStatus() != null ? project.getStatus().toLowerCase() : "";
        if (!List.of("active", "in_progress", "completed").contains(statusLower)) {
            throw new BusinessException("Son tarih yalnızca aktif veya tamamlanmış projeler için uzatılabilir.");
        }

        if (!newEndDate.isAfter(project.getEndDate())) {
            throw new BusinessException(
                    "Yeni bitiş tarihi mevcut bitiş tarihinden ileri olmalıdır. Mevcut: " + project.getEndDate());
        }

        project.setEndDate(newEndDate);

        String formatted = newEndDate.format(DateTimeFormatter.ofPattern("dd.MM.yyyy"));
        projectMemberRepository.findByProjectId(projectId).forEach(pm -> {
            notificationRepository.save(ManagerNotification.builder()
                    .employee(pm.getEmployee())
                    .message("\"" + project.getName() + "\" projesinin bitiş tarihi "
                            + formatted + " olarak güncellendi.")
                    .build());
        });

        audit("UPDATE", "projects", "Son tarih uzatıldı: " + project.getName() + " → " + newEndDate);
    }

    @Override
    public void addMemberWithAuth(Long projectId, Long empId, String actorRole, Long actorEmpId) {
        if ("HR_ADMIN".equals(actorRole) && empId.equals(actorEmpId)) {
            throw new BusinessException("HR Admin kendisini bir projeye ekleyemez.");
        }

        Project project = projectRepository.findById(projectId)
                .orElseThrow(() -> new EntityNotFoundException("Proje bulunamadı."));

        String currentStatus = project.getStatus() != null ? project.getStatus().toLowerCase() : "";
        if (List.of("completed", "cancelled").contains(currentStatus)) {
            throw new BusinessException("Tamamlanmış veya iptal edilmiş projeye üye eklenemez.");
        }

        if ("MANAGER".equals(actorRole)) {
            boolean isLeader = projectMemberRepository
                    .findByProjectIdAndEmployeeId(projectId, actorEmpId)
                    .map(pm -> "Ekip Lideri".equals(pm.getRoleInProject()))
                    .orElse(false);
            if (!isLeader) {
                throw new BusinessException("Yalnızca projenin Ekip Lideri üye ekleyebilir.");
            }
            Employee target = employeeRepository.findById(empId)
                    .orElseThrow(() -> new EntityNotFoundException("Çalışan bulunamadı."));
            Long targetManagerId = target.getManager() != null ? target.getManager().getId() : null;
            if (!actorEmpId.equals(targetManagerId)) {
                throw new BusinessException("Yalnızca yönettiğiniz çalışanları projeye ekleyebilirsiniz.");
            }
        }

        if (projectMemberRepository.countActiveProjectsForEmployee(empId) >= 5) {
            throw new BusinessException("Bu çalışan zaten 5 aktif projede görev alıyor (maksimum).");
        }

        if (projectMemberRepository.existsByProjectIdAndEmployeeId(projectId, empId)) {
            throw new BusinessException("Çalışan zaten bu projeye atanmış.");
        }

        Employee employee = employeeRepository.findById(empId)
                .orElseThrow(() -> new EntityNotFoundException("Çalışan bulunamadı."));
        String sysRole = employee.getUser().getRole();
        String autoRole = List.of("MANAGER", "HR_MANAGER").contains(sysRole) ? "Ekip Lideri" : "Üye";

        if ("Ekip Lideri".equals(autoRole)
                && projectMemberRepository.countByProjectIdAndRoleInProject(projectId, "Ekip Lideri") >= 1) {
            throw new BusinessException("Bu projede zaten bir Ekip Lideri bulunmaktadır.");
        }

        projectMemberRepository.save(ProjectMember.builder()
                .project(project)
                .employee(employee)
                .roleInProject(autoRole)
                .build());

        audit("INSERT", "employee_projects",
                "Çalışan #" + empId + " → Proje #" + projectId + " (" + autoRole + ")");
    }

    @Override
    public void removeMemberWithAuth(Long projectId, Long empId, String actorRole, Long actorEmpId) {
        ProjectMember pm = projectMemberRepository.findByProjectIdAndEmployeeId(projectId, empId)
                .orElseThrow(() -> new EntityNotFoundException("Atama bulunamadı."));

        if ("Ekip Lideri".equals(pm.getRoleInProject())
                && projectMemberRepository.countOtherLeaders(projectId, empId) == 0) {
            throw new BusinessException("Projenin tek Ekip Lideri çıkarılamaz. Önce başka bir Ekip Lideri atayın.");
        }

        projectMemberRepository.delete(pm);
        audit("DELETE", "employee_projects",
                "Çalışan #" + empId + " → Proje #" + projectId + " çıkarıldı");
    }

    @Override
    @Transactional(readOnly = true)
    public boolean canManageProject(String role, Long empId, Project project) {
        if ("HR_ADMIN".equals(role)) return true;
        if ("HR_MANAGER".equals(role)) return true;
        if ("MANAGER".equals(role)) {
            Employee emp = employeeRepository.findById(empId).orElse(null);
            if (emp == null || !emp.getDepartment().getId().equals(project.getDepartment().getId())) {
                return false;
            }
            return projectMemberRepository.findByProjectIdAndEmployeeId(project.getId(), empId)
                    .map(pm -> "Ekip Lideri".equals(pm.getRoleInProject()))
                    .orElse(false);
        }
        return false;
    }

private void autoExpireProjects() {
        List<Project> expired = projectRepository.findExpiredProjects(LocalDate.now());
        if (!expired.isEmpty()) {
            expired.forEach(p -> p.setStatus("completed"));
            projectRepository.saveAll(expired);
            log.info("{} proje otomatik tamamlandı.", expired.size());
        }
    }

    private void audit(String action, String table, String message) {
        auditLogRepository.save(AuditLog.builder()
                .actionType(action)
                .tableName(table)
                .message(message)
                .build());
    }

    private ProjectDto toDto(Project p) {
        return ProjectDto.builder()
                .id(p.getId())
                .title(p.getTitle())
                .description(p.getDescription())
                .startDate(p.getStartDate())
                .deadline(p.getDeadline())
                .status(p.getStatus())
                .departmentId(p.getDepartment() != null ? p.getDepartment().getId() : null)
                .departmentName(p.getDepartment() != null ? p.getDepartment().getName() : null)
                .memberCount(projectMemberRepository.countByProjectId(p.getId()))
                .build();
    }

    private ProjectMemberDto toMemberDto(ProjectMember m) {
        return ProjectMemberDto.builder()
                .id(m.getId())
                .employeeId(m.getEmployee().getId())
                .employeeFullName(m.getEmployee().getFirstName() + " " + m.getEmployee().getLastName())
                .assignedRole(m.getAssignedRole())
                .build();
    }
}
