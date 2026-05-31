package com.example.hrms.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DepartmentDto {

	private Long id;

	@NotBlank
	@Size(max = 32)
	private String code;

	@NotBlank
	@Size(max = 160)
	private String name;

	private Long   managerId;
	private String managerName;
	private long   employeeCount;
	private boolean active;
}
