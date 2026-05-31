package com.example.hrms.scheduler;

import com.example.hrms.entity.AuditLog;
import com.example.hrms.entity.ProjectTodo;
import com.example.hrms.repository.AuditLogRepository;
import com.example.hrms.repository.ProjectTodoRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class TodoDeadlineScheduler {

    private final ProjectTodoRepository todoRepository;
    private final AuditLogRepository auditLogRepository;

@Scheduled(cron = "0 0 0 * * *")
    @Transactional
    public void expireOverdueTodos() {
        List<ProjectTodo> overdue = todoRepository.findByStatusAndTaskDateBefore("TODO", LocalDate.now());

        if (overdue.isEmpty()) {
            log.debug("Süresi geçmiş TODO bulunamadı.");
            return;
        }

        overdue.forEach(todo -> todo.setStatus("FAILED"));
        todoRepository.saveAll(overdue);

        auditLogRepository.save(AuditLog.builder()
                .actionType("AUTO_UPDATE")
                .tableName("project_todos")
                .message(overdue.size() + " süresi geçmiş görev otomatik olarak FAILED yapıldı.")
                .build());

        log.info("Otomatik deadline kontrolü: {} görev FAILED yapıldı.", overdue.size());
    }
}
