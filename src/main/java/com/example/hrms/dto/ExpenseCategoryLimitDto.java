package com.example.hrms.dto;

import jakarta.validation.constraints.*;
import lombok.*;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ExpenseCategoryLimitDto {

    private Long id;

    @NotBlank
    @Size(max = 20)
    private String role;

    @NotBlank
    @Size(max = 50)
    private String category;

    @NotNull
    @DecimalMin("0")
    private BigDecimal maxAmount;

    @Builder.Default
    private boolean allowed = true;
}
