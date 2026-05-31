package com.example.hrms.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.time.LocalTime;

@Data
public class CreateShiftForm {

    @NotBlank(message = "Vardiya adı zorunludur.")
    @Size(max = 50, message = "Vardiya adı en fazla 50 karakter olabilir.")
    private String name;

    @NotNull(message = "Başlangıç saati zorunludur.")
    private LocalTime startTime;

    @NotNull(message = "Bitiş saati zorunludur.")
    private LocalTime endTime;
}
