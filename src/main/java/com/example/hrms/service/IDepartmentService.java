package com.example.hrms.service;

import com.example.hrms.common.dto.ServiceResponse;
import com.example.hrms.dto.DepartmentDto;
import org.springframework.data.domain.Pageable;

public interface IDepartmentService {

	ServiceResponse<DepartmentDto> listAllOrderedByCode();

	ServiceResponse<DepartmentDto> findPage(Pageable pageable, String keyword);

	ServiceResponse<DepartmentDto> getById(Long id);

	ServiceResponse<DepartmentDto> create(DepartmentDto dto);

	ServiceResponse<DepartmentDto> update(Long id, DepartmentDto dto);

	ServiceResponse<DepartmentDto> toggleActive(Long id);
}
