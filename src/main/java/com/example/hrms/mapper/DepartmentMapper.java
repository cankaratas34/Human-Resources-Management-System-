package com.example.hrms.mapper;

import com.example.hrms.dto.DepartmentDto;
import com.example.hrms.dto.DepartmentSummaryDto;
import com.example.hrms.entity.Department;
import org.springframework.stereotype.Component;

@Component
public class DepartmentMapper {

    public DepartmentDto toDto(Department entity) {
        if (entity == null) {
            return null;
        }
        return DepartmentDto.builder()
                .id(entity.getId())
                .code(entity.getCode())
                .name(entity.getName())
                .active(entity.isActive())
                .build();
    }

    public DepartmentSummaryDto toSummaryDto(Department entity) {
        if (entity == null) {
            return null;
        }
        return DepartmentSummaryDto.builder()
                .id(entity.getId())
                .code(entity.getCode())
                .name(entity.getName())
                .build();
    }

    public void copyToEntity(DepartmentDto dto, Department entity) {
        entity.setCode(dto.getCode().trim());
        entity.setName(dto.getName().trim());
    }

    public Department toNewEntity(DepartmentDto dto) {
        Department department = new Department();
        copyToEntity(dto, department);
        return department;
    }
}
