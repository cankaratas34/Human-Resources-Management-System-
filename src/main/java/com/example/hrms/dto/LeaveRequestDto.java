package com.example.hrms.dto;

import com.example.hrms.common.dto.UserSummaryDto;
import lombok.Builder;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@Builder
public class LeaveRequestDto {

    private Long id;
    private UserSummaryDto employee;
    private String leaveType;
    private LocalDate startDate;
    private LocalDate endDate;
    private int totalDays;
    private String status;
    private String reason;
    private LocalDateTime createdAt;
}
