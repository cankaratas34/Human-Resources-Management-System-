package com.example.hrms.service;

import com.example.hrms.common.dto.ServiceResponse;
import com.example.hrms.dto.AuditLogDto;
import org.springframework.data.domain.Pageable;

public interface IAuditLogService {
    ServiceResponse<AuditLogDto> findPage(Pageable pageable, String actionType, String tableName);
}
