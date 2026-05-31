package com.example.hrms.service;

import com.example.hrms.common.dto.ServiceResponse;
import com.example.hrms.dto.RoleDto;
import org.springframework.data.domain.Pageable;

public interface IRoleService {

    ServiceResponse<RoleDto> findPage(Pageable pageable, String keyword, Long departmentId);

    ServiceResponse<RoleDto> getById(Long id);

    ServiceResponse<RoleDto> create(RoleDto dto);

    ServiceResponse<RoleDto> update(Long id, RoleDto dto);

    ServiceResponse<RoleDto> deleteById(Long id);
}
