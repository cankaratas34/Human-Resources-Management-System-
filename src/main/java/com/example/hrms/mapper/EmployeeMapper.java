package com.example.hrms.mapper;

import com.example.hrms.dto.EmployeeDto;
import com.example.hrms.entity.Department;
import com.example.hrms.entity.Employee;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class EmployeeMapper {

    private final DepartmentMapper departmentMapper;

    public EmployeeDto toDto(Employee entity) {
        if (entity == null) return null;
        return EmployeeDto.builder()
                .id(entity.getId())
                .firstName(entity.getFirstName())
                .lastName(entity.getLastName())
                .email(entity.getEmail())
                .departmentId(entity.getDepartment() != null ? entity.getDepartment().getId() : null)
                .department(entity.getDepartment() != null ? departmentMapper.toSummaryDto(entity.getDepartment()) : null)
                .hireDate(entity.getHireDate())
                .phone(entity.getPhone())
                .systemRole(entity.getUser() != null ? entity.getUser().getRole() : null)
                .managerId(entity.getManager() != null ? entity.getManager().getId() : null)
                .roleId(entity.getRole() != null ? entity.getRole().getId() : null)
                .active(entity.isActive())
                .build();
    }

    public void copyToEntity(EmployeeDto dto, Employee entity, Department department) {
        entity.setFirstName(dto.getFirstName().trim());
        entity.setLastName(dto.getLastName().trim());
        entity.setEmail(dto.getEmail().trim().toLowerCase());
        entity.setDepartment(department);
        entity.setHireDate(dto.getHireDate());
        entity.setPhone(dto.getPhone());
    }

    public Employee toNewEntity(EmployeeDto dto, Department department) {
        Employee employee = new Employee();
        copyToEntity(dto, employee, department);
        return employee;
    }
}
