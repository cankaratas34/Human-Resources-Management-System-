package com.example.hrms.service.impl;

import com.example.hrms.dto.CreateTodoForm;
import com.example.hrms.dto.ProjectTodoDto;
import com.example.hrms.entity.*;
import com.example.hrms.exception.BusinessException;
import com.example.hrms.repository.*;
import com.example.hrms.service.IProjectTodoService;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Slf4j
@Service
@Transactional
@RequiredArgsConstructor
public class ProjectTodoServiceImpl implements IProjectTodoService {

    private final ProjectTodoRepository todoRepository;
    private final ProjectRepository projectRepository;
    private final ProjectMemberRepository memberRepository;
    private final EmployeeRepository employeeRepository;
    private final AuditLogRepository auditLogRepository;

    @Override
    public void createTodo(Long projectId, CreateTodoForm form, Long actorEmpId) {
        if (form.getTaskDate().isBefore(LocalDate.now())) {
            throw new BusinessException("Görev tarihi geçmiş bir tarih olamaz.");
        }

        ProjectMember actorMember = memberRepository.findByProjectIdAndEmployeeId(projectId, actorEmpId)
                .orElseThrow(() -> new BusinessException("Bu projeye erişim yetkiniz yok."));
        if (!"Ekip Lideri".equals(actorMember.getRoleInProject())) {
            throw new BusinessException("Görev yalnızca projenin Ekip Lideri tarafından oluşturulabilir.");
        }

        if (!memberRepository.existsByProjectIdAndEmployeeId(projectId, form.getAssignedEmployeeId())) {
            throw new BusinessException("Görev yalnızca projenin üyelerine atanabilir.");
        }

        Project project = projectRepository.findById(projectId)
                .orElseThrow(() -> new EntityNotFoundException("Proje bulunamadı."));
        Employee assigned = employeeRepository.findById(form.getAssignedEmployeeId())
                .orElseThrow(() -> new EntityNotFoundException("Çalışan bulunamadı."));

        ProjectTodo todo = ProjectTodo.builder()
                .project(project)
                .assignedEmployee(assigned)
                .title(form.getTitle())
                .description(form.getDescription())
                .taskDate(form.getTaskDate())
                .status("TODO")
                .build();
        todoRepository.save(todo);

        audit("INSERT", "project_todos",
                "Görev oluşturuldu: \"" + form.getTitle() + "\" → Proje #" + projectId
                + ", Atanan: #" + form.getAssignedEmployeeId());
        log.info("Todo oluşturuldu | proje={} görev='{}'", projectId, form.getTitle());
    }

    @Override
    public void updateStatus(Long projectId, Long todoId, String status, Long actorEmpId) {
        if (!List.of("COMPLETED", "FAILED").contains(status)) {
            throw new BusinessException("Geçersiz durum değeri.");
        }

        ProjectTodo todo = todoRepository.findById(todoId)
                .orElseThrow(() -> new EntityNotFoundException("Görev bulunamadı."));

        if (!todo.getProject().getId().equals(projectId)) {
            throw new BusinessException("Bu görev bu projeye ait değil.");
        }

        if (!"TODO".equals(todo.getStatus())) {
            throw new BusinessException("Bu görev zaten güncellenmiş.");
        }

        if (!todo.getAssignedEmployee().getId().equals(actorEmpId)) {
            throw new BusinessException("Yalnızca size atanan görevi güncelleyebilirsiniz.");
        }

        todo.setStatus(status);
        audit("UPDATE", "project_todos", "Görev durumu: #" + todoId + " → " + status);
        log.info("Todo durumu güncellendi | id={} durum={}", todoId, status);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProjectTodoDto> getTodosForProject(Long projectId, Long viewerEmpId) {
        return todoRepository.findByProjectIdOrderByTaskDateAsc(projectId).stream()
                .map(t -> ProjectTodoDto.builder()
                        .id(t.getId())
                        .title(t.getTitle())
                        .description(t.getDescription())
                        .taskDate(t.getTaskDate())
                        .status(t.getStatus())
                        .assignedEmployeeId(t.getAssignedEmployee().getId())
                        .assignedEmployeeName(
                                t.getAssignedEmployee().getFirstName() + " " + t.getAssignedEmployee().getLastName())
                        .canUpdate("TODO".equals(t.getStatus())
                                && t.getAssignedEmployee().getId().equals(viewerEmpId))
                        .build())
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public Map<String, Long> getProgressCounts(Long projectId) {
        long total = todoRepository.countByProjectId(projectId);
        long completed = todoRepository.countByProjectIdAndStatus(projectId, "COMPLETED");
        long failed = todoRepository.countByProjectIdAndStatus(projectId, "FAILED");
        long pending = total - completed - failed;
        Map<String, Long> map = new HashMap<>();
        map.put("total", total);
        map.put("completed", completed);
        map.put("failed", failed);
        map.put("pending", pending);
        return map;
    }

    private void audit(String action, String table, String message) {
        auditLogRepository.save(AuditLog.builder()
                .actionType(action)
                .tableName(table)
                .message(message)
                .build());
    }
}
