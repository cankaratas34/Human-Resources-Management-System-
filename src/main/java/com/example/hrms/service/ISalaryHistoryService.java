package com.example.hrms.service;

import com.example.hrms.common.dto.ServiceResponse;
import com.example.hrms.dto.SalaryHistoryDto;
import org.springframework.data.domain.Pageable;

public interface ISalaryHistoryService {
    ServiceResponse<SalaryHistoryDto> findPage(Pageable pageable, Long employeeId);
    ServiceResponse<SalaryHistoryDto> getByEmployee(Long employeeId);
}
