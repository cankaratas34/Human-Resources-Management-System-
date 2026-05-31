package com.example.hrms.dto;

import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.time.LocalDate;

@Data
public class CreateProjectForm {

    @NotBlank(message = "Proje adı zorunludur.")
    @Size(max = 150)
    private String name;

    @NotNull(message = "Departman seçiniz.")
    private Long departmentId;

    @NotNull(message = "Başlangıç tarihi zorunludur.")
    @FutureOrPresent(message = "Başlangıç tarihi geçmiş bir tarih olamaz.")
    private LocalDate startDate = LocalDate.now();

    @NotNull(message = "Bitiş tarihi zorunludur.")
    @FutureOrPresent(message = "Bitiş tarihi geçmiş bir tarih olamaz.")
    private LocalDate endDate;

    private String description;

    private String status = "active";
}
