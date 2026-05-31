package com.example.hrms.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class EmployeeDto {

    private Long id;

    @NotBlank
    @Size(max = 80)
    private String firstName;

    @NotBlank
    @Size(max = 80)
    private String lastName;

    @Email
    @NotBlank
    @Size(max = 160)
    private String email;

    @NotNull
    private Long departmentId;

    private DepartmentSummaryDto department;

    private LocalDate hireDate;

    @Size(max = 20)
    private String phone;

    @Size(max = 20)
    private String systemRole;

    private Long managerId;

    private Long roleId;

    private boolean active;

@Size(min = 6, max = 100, message = "Şifre en az 6 karakter olmalıdır")
    private String password;
}
