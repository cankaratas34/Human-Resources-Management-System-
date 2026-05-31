package com.example.hrms.dto;

import jakarta.validation.constraints.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PayslipDto {

    private Long id;

    @NotNull
    private Long employeeId;

    private String employeeName;

    @NotNull
    private Short payPeriodYear;

    @NotNull
    @Min(1) @Max(12)
    private Byte payPeriodMonth;

    @NotNull
    @DecimalMin("0")
    private BigDecimal basicSalary;

    @Builder.Default
    @DecimalMin("0")
    private BigDecimal bonusAmount = BigDecimal.ZERO;

    @Builder.Default
    @DecimalMin("0")
    private BigDecimal deductionAmount = BigDecimal.ZERO;

    private BigDecimal netSalary;

    private LocalDate paymentDate;
}
