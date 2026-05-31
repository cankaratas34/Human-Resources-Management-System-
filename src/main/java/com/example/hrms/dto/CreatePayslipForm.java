package com.example.hrms.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class CreatePayslipForm {

    @NotNull(message = "Çalışan seçiniz.")
    private Long employeeId;

    private Short payPeriodYear;
    private Byte payPeriodMonth;

    @NotNull(message = "Temel maaş zorunludur.")
    @DecimalMin(value = "0.01", message = "Temel maaş 0'dan büyük olmalıdır.")
    private BigDecimal basicSalary;

    private BigDecimal bonusAmount = BigDecimal.ZERO;

    private BigDecimal deductionAmount = BigDecimal.ZERO;
}
