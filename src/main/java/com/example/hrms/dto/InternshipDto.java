package com.example.hrms.dto;

import jakarta.validation.constraints.*;
import lombok.*;

import java.time.LocalDate;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class InternshipDto {

    private Long id;

    @NotNull
    private Long employeeId;

    private String employeeName;

    @NotBlank
    @Size(max = 150)
    private String universityName;

    @NotNull
    private LocalDate startDate;

    @NotNull
    private LocalDate endDate;

    @Builder.Default
    private String status = "active";
}
