package com.example.hrms.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.LocalDate;

@Data
public class AssignShiftForm {

    @NotNull(message = "Çalışan seçiniz.")
    private Long employeeId;

    @NotNull(message = "Vardiya seçiniz.")
    private Long shiftId;

    @NotNull(message = "Tarih seçiniz.")
    private LocalDate shiftDate;
}
