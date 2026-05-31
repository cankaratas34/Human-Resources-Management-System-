package com.example.hrms.service;

import com.example.hrms.common.dto.ServiceResponse;
import com.example.hrms.dto.EmployeeDto;
import org.springframework.data.domain.Pageable;

public interface IEmployeeService {

	ServiceResponse<EmployeeDto> findPage(Pageable pageable, String keyword);

	ServiceResponse<EmployeeDto> findPage(Pageable pageable, String keyword, String excludeSystemRole);

	ServiceResponse<EmployeeDto> findPage(Pageable pageable, String keyword, String excludeSystemRole, boolean activeOnly);

	ServiceResponse<EmployeeDto> getById(Long id);

	ServiceResponse<EmployeeDto> create(EmployeeDto dto);

	ServiceResponse<EmployeeDto> update(Long id, EmployeeDto dto);

	ServiceResponse<EmployeeDto> toggleActive(Long id);
}
