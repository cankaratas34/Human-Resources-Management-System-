package com.example.hrms.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ShiftAssignmentDto {

    private Long id;
    private Long employeeId;
    private String employeeFullName;
    private Long shiftId;
    private String shiftName;
    private LocalDate effectiveFrom;
    private LocalDate effectiveTo;
    private boolean active;
}
