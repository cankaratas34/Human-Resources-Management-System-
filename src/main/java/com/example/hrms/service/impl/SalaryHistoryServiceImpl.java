package com.example.hrms.service.impl;

import com.example.hrms.common.dto.PaginationMeta;
import com.example.hrms.common.dto.ServiceResponse;
import com.example.hrms.dto.SalaryHistoryDto;
import com.example.hrms.entity.SalaryHistory;
import com.example.hrms.repository.SalaryHistoryRepository;
import com.example.hrms.service.ISalaryHistoryService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class SalaryHistoryServiceImpl implements ISalaryHistoryService {

    private final SalaryHistoryRepository salaryHistoryRepository;

    @Override
    @Transactional(readOnly = true)
    public ServiceResponse<SalaryHistoryDto> findPage(Pageable pageable, Long employeeId) {
        Specification<SalaryHistory> spec = (root, q, cb) ->
                employeeId != null ? cb.equal(root.get("employee").get("id"), employeeId) : cb.conjunction();
        Page<SalaryHistory> page = salaryHistoryRepository.findAll(spec, pageable);
        PaginationMeta meta = PaginationMeta.builder()
                .page(page.getNumber()).size(page.getSize())
                .totalElements(page.getTotalElements()).totalPages(page.getTotalPages())
                .build();
        return ServiceResponse.successList(page.map(this::toDto).getContent(), meta);
    }

    @Override
    @Transactional(readOnly = true)
    public ServiceResponse<SalaryHistoryDto> getByEmployee(Long employeeId) {
        List<SalaryHistoryDto> list = salaryHistoryRepository
                .findByEmployeeIdOrderByEffectiveDateDesc(employeeId)
                .stream().map(this::toDto).collect(Collectors.toList());
        return ServiceResponse.successList(list, null);
    }

    private SalaryHistoryDto toDto(SalaryHistory s) {
        return SalaryHistoryDto.builder()
                .id(s.getId())
                .employeeId(s.getEmployee().getId())
                .employeeName(s.getEmployee().getFirstName() + " " + s.getEmployee().getLastName())
                .oldSalary(s.getOldSalary())
                .newSalary(s.getNewSalary())
                .effectiveDate(s.getEffectiveDate())
                .createdAt(s.getCreatedAt())
                .build();
    }
}
