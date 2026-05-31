package com.example.hrms.service.impl;

import com.example.hrms.common.dto.PaginationMeta;
import com.example.hrms.common.dto.ServiceResponse;
import com.example.hrms.dto.InternshipDto;
import com.example.hrms.entity.Employee;
import com.example.hrms.entity.Internship;
import com.example.hrms.repository.EmployeeRepository;
import com.example.hrms.repository.InternshipRepository;
import com.example.hrms.service.IInternshipService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
public class InternshipServiceImpl implements IInternshipService {

    private final InternshipRepository internshipRepository;
    private final EmployeeRepository employeeRepository;

    @Override
    @Transactional(readOnly = true)
    public ServiceResponse<InternshipDto> findPage(Pageable pageable, String keyword, String status) {
        Specification<Internship> spec = (root, q, cb) -> cb.conjunction();
        if (StringUtils.hasText(status) && !"ALL".equals(status)) {
            spec = spec.and((root, q, cb) -> cb.equal(root.get("status"), status));
        }
        if (StringUtils.hasText(keyword)) {
            String pattern = "%" + keyword.toLowerCase() + "%";
            spec = spec.and((root, q, cb) -> {
                q.distinct(true);
                var emp = root.join("employee", jakarta.persistence.criteria.JoinType.LEFT);
                return cb.or(
                        cb.like(cb.lower(root.get("universityName")), pattern),
                        cb.like(cb.lower(emp.get("firstName")), pattern),
                        cb.like(cb.lower(emp.get("lastName")), pattern)
                );
            });
        }
        Page<Internship> page = internshipRepository.findAll(spec, pageable);
        PaginationMeta meta = PaginationMeta.builder()
                .page(page.getNumber()).size(page.getSize())
                .totalElements(page.getTotalElements()).totalPages(page.getTotalPages())
                .build();
        return ServiceResponse.successList(page.map(this::toDto).getContent(), meta);
    }

    @Override
    @Transactional(readOnly = true)
    public ServiceResponse<InternshipDto> getById(Long id) {
        return internshipRepository.findById(id)
                .map(i -> ServiceResponse.successEntity(toDto(i)))
                .orElseGet(() -> ServiceResponse.failure("Staj kaydı bulunamadı."));
    }

    @Override
    @Transactional
    public ServiceResponse<InternshipDto> create(InternshipDto dto) {
        Optional<Employee> empOpt = employeeRepository.findById(dto.getEmployeeId());
        if (empOpt.isEmpty()) return ServiceResponse.failure("Çalışan bulunamadı.");
        if (dto.getEndDate().isBefore(dto.getStartDate()))
            return ServiceResponse.failure("Bitiş tarihi başlangıçtan önce olamaz.");
        Internship i = Internship.builder()
                .employee(empOpt.get())
                .universityName(dto.getUniversityName())
                .startDate(dto.getStartDate())
                .endDate(dto.getEndDate())
                .status(StringUtils.hasText(dto.getStatus()) ? dto.getStatus() : "active")
                .build();
        return ServiceResponse.successEntity(toDto(internshipRepository.save(i)));
    }

    @Override
    @Transactional
    public ServiceResponse<InternshipDto> update(Long id, InternshipDto dto) {
        return internshipRepository.findById(id).map(i -> {
            if (dto.getEndDate().isBefore(dto.getStartDate()))
                return ServiceResponse.<InternshipDto>failure("Bitiş tarihi başlangıçtan önce olamaz.");
            i.setUniversityName(dto.getUniversityName());
            i.setStartDate(dto.getStartDate());
            i.setEndDate(dto.getEndDate());
            i.setStatus(dto.getStatus());
            return ServiceResponse.successEntity(toDto(internshipRepository.save(i)));
        }).orElseGet(() -> ServiceResponse.failure("Staj kaydı bulunamadı."));
    }

    @Override
    @Transactional
    public ServiceResponse<InternshipDto> deleteById(Long id) {
        return internshipRepository.findById(id).map(i -> {
            internshipRepository.delete(i);
            return ServiceResponse.<InternshipDto>successMessage("Staj kaydı silindi.");
        }).orElseGet(() -> ServiceResponse.failure("Staj kaydı bulunamadı."));
    }

    private InternshipDto toDto(Internship i) {
        return InternshipDto.builder()
                .id(i.getId())
                .employeeId(i.getEmployee().getId())
                .employeeName(i.getEmployee().getFirstName() + " " + i.getEmployee().getLastName())
                .universityName(i.getUniversityName())
                .startDate(i.getStartDate())
                .endDate(i.getEndDate())
                .status(i.getStatus())
                .build();
    }
}
