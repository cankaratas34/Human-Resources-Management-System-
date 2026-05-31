package com.example.hrms.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.math.BigDecimal;

@Data
@AllArgsConstructor
public class PayrollSuggestionResponse {
    private BigDecimal salary;
    private BigDecimal bonus;
    private BigDecimal deduction;
    private BigDecimal minSalary;
    private BigDecimal maxSalary;
    private BigDecimal lastScore;
}
