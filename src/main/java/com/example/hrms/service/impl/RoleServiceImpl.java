package com.example.hrms.service.impl;

import com.example.hrms.common.dto.PaginationMeta;
import com.example.hrms.common.dto.ServiceResponse;
import com.example.hrms.dto.RoleDto;
import com.example.hrms.entity.Department;
import com.example.hrms.entity.Role;
import com.example.hrms.repository.DepartmentRepository;
import com.example.hrms.repository.RoleRepository;
import com.example.hrms.service.IRoleService;
import com.example.hrms.specification.RoleSpecification;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class RoleServiceImpl implements IRoleService {

    private final RoleRepository       roleRepository;
    private final DepartmentRepository departmentRepository;

    @Override
    @Transactional(readOnly = true)
    public ServiceResponse<RoleDto> findPage(Pageable pageable, String keyword, Long departmentId) {
        log.info("Rol sayfalı liste | sayfa={}, boyut={}, anahtar={}, deptId={}",
                pageable.getPageNumber(), pageable.getPageSize(), keyword, departmentId);
        Page<Role> page = roleRepository.findAll(RoleSpecification.filter(keyword, departmentId), pageable);
        PaginationMeta meta = PaginationMeta.builder()
                .page(page.getNumber()).size(page.getSize())
                .totalElements(page.getTotalElements()).totalPages(page.getTotalPages())
                .build();
        List<RoleDto> dtos = page.getContent().stream().map(this::toDto).collect(Collectors.toList());
        return ServiceResponse.successList(dtos, meta);
    }

    @Override
    @Transactional(readOnly = true)
    public ServiceResponse<RoleDto> getById(Long id) {
        return roleRepository.findById(id)
                .map(r -> ServiceResponse.successEntity(toDto(r)))
                .orElseGet(() -> ServiceResponse.failure("Rol bulunamadı."));
    }

    @Override
    @Transactional
    public ServiceResponse<RoleDto> create(RoleDto dto) {
        if (!StringUtils.hasText(dto.getTitle())) {
            return ServiceResponse.failure("Rol unvanı boş olamaz.");
        }
        if (roleRepository.existsByTitleIgnoreCase(dto.getTitle().trim())) {
            return ServiceResponse.failure("Bu unvan ile kayıtlı rol zaten var.");
        }
        log.info("Rol oluşturma | unvan={}", dto.getTitle());
        Role saved = roleRepository.save(toNewEntity(dto));
        return ServiceResponse.successEntity(toDto(saved));
    }

    @Override
    @Transactional
    public ServiceResponse<RoleDto> update(Long id, RoleDto dto) {
        Optional<Role> existingOpt = roleRepository.findById(id);
        if (existingOpt.isEmpty()) {
            return ServiceResponse.failure("Güncellenecek rol bulunamadı.");
        }
        if (!StringUtils.hasText(dto.getTitle())) {
            return ServiceResponse.failure("Rol unvanı boş olamaz.");
        }
        Optional<Role> dupTitle = roleRepository.findByTitleIgnoreCase(dto.getTitle().trim());
        if (dupTitle.isPresent() && !dupTitle.get().getId().equals(id)) {
            return ServiceResponse.failure("Bu unvan başka bir role ait.");
        }
        log.info("Rol güncelleme | id={}", id);
        Role existing = existingOpt.get();
        copyToEntity(dto, existing);
        return ServiceResponse.successEntity(toDto(roleRepository.save(existing)));
    }

    @Override
    @Transactional
    public ServiceResponse<RoleDto> deleteById(Long id) {
        log.info("Rol silme | id={}", id);
        return roleRepository.findById(id)
                .map(role -> {
                    roleRepository.delete(role);
                    return ServiceResponse.<RoleDto>successMessage("Rol silindi.");
                })
                .orElseGet(() -> ServiceResponse.failure("Silinecek rol bulunamadı."));
    }

private RoleDto toDto(Role role) {
        Department dept = role.getDepartment();
        return RoleDto.builder()
                .id(role.getId())
                .title(role.getTitle())
                .departmentId(dept != null ? dept.getId() : null)
                .departmentName(dept != null ? dept.getName() : null)
                .baseSalaryMin(role.getBaseSalaryMin())
                .baseSalaryMax(role.getBaseSalaryMax())
                .jobDescription(role.getJobDescription())
                .active(role.isActive())
                .build();
    }

    private Role toNewEntity(RoleDto dto) {
        return Role.builder()
                .title(dto.getTitle().trim())
                .department(resolveDept(dto.getDepartmentId()))
                .minSalary(dto.getBaseSalaryMin())
                .maxSalary(dto.getBaseSalaryMax())
                .active(true)
                .build();
    }

    private void copyToEntity(RoleDto dto, Role entity) {
        entity.setTitle(dto.getTitle().trim());
        entity.setDepartment(resolveDept(dto.getDepartmentId()));
        entity.setMinSalary(dto.getBaseSalaryMin());
        entity.setMaxSalary(dto.getBaseSalaryMax());
    }

    private Department resolveDept(Long deptId) {
        return deptId != null ? departmentRepository.findById(deptId).orElse(null) : null;
    }
}
