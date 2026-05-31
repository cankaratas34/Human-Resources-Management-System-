package com.example.hrms.dto;

import lombok.*;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AuditLogDto {

    private Long id;
    private String actionType;
    private String tableName;
    private String message;
    private LocalDateTime createdAt;
}
