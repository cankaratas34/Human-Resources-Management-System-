package com.example.hrms.service;

import com.example.hrms.common.dto.ServiceResponse;
import com.example.hrms.dto.ExpenseCategoryLimitDto;
import org.springframework.data.domain.Pageable;

public interface IExpenseCategoryLimitService {
    ServiceResponse<ExpenseCategoryLimitDto> findPage(Pageable pageable, String role);
    ServiceResponse<ExpenseCategoryLimitDto> update(Long id, ExpenseCategoryLimitDto dto);
}
