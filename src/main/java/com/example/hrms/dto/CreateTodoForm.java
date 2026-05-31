package com.example.hrms.dto;

import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.time.LocalDate;

@Data
public class CreateTodoForm {

    @NotBlank(message = "Görev başlığı zorunludur.")
    @Size(max = 200, message = "Görev başlığı en fazla 200 karakter olabilir.")
    private String title;

    private String description;

    @NotNull(message = "Görev tarihi zorunludur.")
    @FutureOrPresent(message = "Görev tarihi geçmiş bir tarih olamaz.")
    private LocalDate taskDate;

    @NotNull(message = "Atanacak çalışan seçiniz.")
    private Long assignedEmployeeId;
}
