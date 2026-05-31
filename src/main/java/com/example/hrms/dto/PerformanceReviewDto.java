package com.example.hrms.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;

import java.math.BigDecimal;
import java.time.LocalDate;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PerformanceReviewDto {

    private Long id;
    private Long employeeId;
    private String employeeFullName;
    private Long reviewerId;
    private String reviewerFullName;
    private String reviewPeriod;
    private int technicalScore;
    private int softSkillsScore;
    private BigDecimal overallRating;
    private String feedback;
    private LocalDate reviewDate;
    private String workflowStatus;

    @DecimalMin(value = "1.00", message = "Score must be at least 1.00.")
    @DecimalMax(value = "10.00", message = "Score must be at most 10.00.")
    private BigDecimal score;
    private int reviewYear;
    private String notes;
}
