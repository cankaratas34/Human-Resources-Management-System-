package com.example.hrms.controller.api;

import com.example.hrms.common.dto.ServiceResponse;
import com.example.hrms.dto.AuditLogDto;
import com.example.hrms.service.IAuditLogService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/audit-logs")
@RequiredArgsConstructor
public class AuditLogApiController {

    private final IAuditLogService auditLogService;

    @GetMapping
    public ResponseEntity<ServiceResponse<AuditLogDto>> list(
            @PageableDefault(size = 20) Pageable pageable,
            @RequestParam(required = false) String actionType,
            @RequestParam(required = false) String tableName) {
        ServiceResponse<AuditLogDto> body = auditLogService.findPage(pageable, actionType, tableName);
        ApiResponseSupport.attachCurrentUser(body);
        return ResponseEntity.ok(body);
    }
}
