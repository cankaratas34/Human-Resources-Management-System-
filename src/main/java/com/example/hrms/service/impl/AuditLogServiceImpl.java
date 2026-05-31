package com.example.hrms.service.impl;

import com.example.hrms.common.dto.PaginationMeta;
import com.example.hrms.common.dto.ServiceResponse;
import com.example.hrms.dto.AuditLogDto;
import com.example.hrms.entity.AuditLog;
import com.example.hrms.repository.AuditLogRepository;
import com.example.hrms.service.IAuditLogService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
@RequiredArgsConstructor
public class AuditLogServiceImpl implements IAuditLogService {

    private final AuditLogRepository auditLogRepository;

    @Override
    @Transactional(readOnly = true)
    public ServiceResponse<AuditLogDto> findPage(Pageable pageable, String actionType, String tableName) {
        Specification<AuditLog> spec = (root, q, cb) -> cb.conjunction();
        if (StringUtils.hasText(actionType) && !"ALL".equals(actionType)) {
            spec = spec.and((root, q, cb) -> cb.equal(root.get("actionType"), actionType));
        }
        if (StringUtils.hasText(tableName) && !"ALL".equals(tableName)) {
            spec = spec.and((root, q, cb) -> cb.equal(root.get("tableName"), tableName));
        }
        Page<AuditLog> page = auditLogRepository.findAll(spec, pageable);
        PaginationMeta meta = PaginationMeta.builder()
                .page(page.getNumber()).size(page.getSize())
                .totalElements(page.getTotalElements()).totalPages(page.getTotalPages())
                .build();
        return ServiceResponse.successList(page.map(this::toDto).getContent(), meta);
    }

    private AuditLogDto toDto(AuditLog a) {
        return AuditLogDto.builder()
                .id(a.getId())
                .actionType(a.getActionType())
                .tableName(a.getTableName())
                .message(a.getMessage())
                .createdAt(a.getCreatedAt())
                .build();
    }
}
