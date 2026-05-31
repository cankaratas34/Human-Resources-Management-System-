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
public class PayrollResponse {

    private Long employeeId;
    private String fullName;
    private String department;
    private int month;
    private int year;
    private BigDecimal baseSalary;
    private int totalWorkDays;
    private int presentDays;
    private int absentDays;
    private int unpaidLeaveDays;
    private BigDecimal dailyRate;
    private BigDecimal deduction;
    private BigDecimal approvedExpenses;
    private BigDecimal netPayout;
}
