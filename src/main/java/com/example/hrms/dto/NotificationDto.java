package com.example.hrms.dto;

import lombok.*;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class NotificationDto {

    private Long id;
    private Long employeeId;
    private String employeeName;
    private String message;
    private boolean read;
    private LocalDateTime createdAt;
}
