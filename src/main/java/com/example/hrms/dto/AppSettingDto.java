package com.example.hrms.dto;

import jakarta.validation.constraints.*;
import lombok.*;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AppSettingDto {

    @NotBlank
    @Size(max = 50)
    private String key;

    @NotBlank
    @Size(max = 255)
    private String value;

    @Size(max = 255)
    private String description;
}
