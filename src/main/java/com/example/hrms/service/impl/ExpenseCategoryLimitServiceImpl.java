package com.example.hrms.service.impl;

import com.example.hrms.common.dto.PaginationMeta;
import com.example.hrms.common.dto.ServiceResponse;
import com.example.hrms.dto.ExpenseCategoryLimitDto;
import com.example.hrms.entity.ExpenseCategoryLimit;
import com.example.hrms.repository.ExpenseCategoryLimitRepository;
import com.example.hrms.service.IExpenseCategoryLimitService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
@RequiredArgsConstructor
public class ExpenseCategoryLimitServiceImpl implements IExpenseCategoryLimitService {

    private final ExpenseCategoryLimitRepository limitRepository;

    @Override
    @Transactional(readOnly = true)
    public ServiceResponse<ExpenseCategoryLimitDto> findPage(Pageable pageable, String role) {
        Specification<ExpenseCategoryLimit> spec = (root, q, cb) -> cb.conjunction();
        if (StringUtils.hasText(role) && !"ALL".equals(role)) {
            spec = spec.and((root, q, cb) -> cb.equal(root.get("role"), role));
        }
        Page<ExpenseCategoryLimit> page = limitRepository.findAll(spec, pageable);
        PaginationMeta meta = PaginationMeta.builder()
                .page(page.getNumber()).size(page.getSize())
                .totalElements(page.getTotalElements()).totalPages(page.getTotalPages())
                .build();
        return ServiceResponse.successList(page.map(this::toDto).getContent(), meta);
    }

    @Override
    @Transactional
    public ServiceResponse<ExpenseCategoryLimitDto> update(Long id, ExpenseCategoryLimitDto dto) {
        return limitRepository.findById(id).map(l -> {
            l.setMaxAmount(dto.getMaxAmount());
            l.setAllowed(dto.isAllowed());
            return ServiceResponse.successEntity(toDto(limitRepository.save(l)));
        }).orElseGet(() -> ServiceResponse.failure("Limit kaydı bulunamadı."));
    }

    private ExpenseCategoryLimitDto toDto(ExpenseCategoryLimit l) {
        return ExpenseCategoryLimitDto.builder()
                .id(l.getId())
                .role(l.getRole())
                .category(l.getCategory())
                .maxAmount(l.getMaxAmount())
                .allowed(l.isAllowed())
                .build();
    }
}
