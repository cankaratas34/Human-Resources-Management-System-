package com.example.hrms.service;

import com.example.hrms.common.dto.ServiceResponse;
import com.example.hrms.dto.InternshipDto;
import org.springframework.data.domain.Pageable;

public interface IInternshipService {
    ServiceResponse<InternshipDto> findPage(Pageable pageable, String keyword, String status);
    ServiceResponse<InternshipDto> getById(Long id);
    ServiceResponse<InternshipDto> create(InternshipDto dto);
    ServiceResponse<InternshipDto> update(Long id, InternshipDto dto);
    ServiceResponse<InternshipDto> deleteById(Long id);
}
