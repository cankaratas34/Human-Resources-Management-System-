package com.example.hrms.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProjectTodoDto {

    private Long id;
    private String title;
    private String description;
    private LocalDate taskDate;
    private String status;
    private Long assignedEmployeeId;
    private String assignedEmployeeName;
    private boolean canUpdate;
}
