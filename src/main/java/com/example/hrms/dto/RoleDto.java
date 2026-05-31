package com.example.hrms.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RoleDto {

    private Long id;
    private String title;
    private Long departmentId;
    private String departmentName;
    private BigDecimal baseSalaryMin;
    private BigDecimal baseSalaryMax;
    private String jobDescription;
    private boolean active;
}
