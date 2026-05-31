package com.example.hrms.service.impl;

import com.example.hrms.common.dto.PaginationMeta;
import com.example.hrms.common.dto.ServiceResponse;
import com.example.hrms.dto.DepartmentDto;
import com.example.hrms.entity.Department;
import com.example.hrms.mapper.DepartmentMapper;
import com.example.hrms.repository.DepartmentRepository;
import com.example.hrms.repository.EmployeeRepository;
import com.example.hrms.service.IDepartmentService;
import com.example.hrms.specification.DepartmentSpecification;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class DepartmentServiceImpl implements IDepartmentService {

	private final DepartmentRepository departmentRepository;

	private final EmployeeRepository employeeRepository;

	private final DepartmentMapper departmentMapper;

	@Override
	@Transactional(readOnly = true)
	public ServiceResponse<DepartmentDto> listAllOrderedByCode() {
		log.info("Aktif departmanlar (seçim listesi) getiriliyor.");
		var dtos = departmentRepository.findByActiveTrueOrderByCodeAsc().stream()
				.map(departmentMapper::toDto)
				.toList();
		return ServiceResponse.successList(dtos);
	}

	@Override
	@Transactional(readOnly = true)
	public ServiceResponse<DepartmentDto> findPage(Pageable pageable, String keyword) {
		log.info("Departman sayfalı liste sorgusu | sayfa={}, boyut={}, anahtarKelime={}",
				pageable.getPageNumber(), pageable.getPageSize(), keyword);
		Page<Department> page = departmentRepository.findAll(DepartmentSpecification.keyword(keyword), pageable);
		PaginationMeta pagination = PaginationMeta.builder()
				.page(page.getNumber())
				.size(page.getSize())
				.totalElements(page.getTotalElements())
				.totalPages(page.getTotalPages())
				.build();
		List<DepartmentDto> dtos = page.getContent().stream().map(dept -> {
			DepartmentDto dto = departmentMapper.toDto(dept);
			dto.setEmployeeCount(employeeRepository.countByDepartment_Id(dept.getId()));
			return dto;
		}).collect(Collectors.toList());
		return ServiceResponse.successList(dtos, pagination);
	}

	@Override
	@Transactional(readOnly = true)
	public ServiceResponse<DepartmentDto> getById(Long id) {
		log.info("Departman detay sorgusu | id={}", id);
		return departmentRepository.findById(id)
				.map(d -> ServiceResponse.successEntity(departmentMapper.toDto(d)))
				.orElseGet(() -> ServiceResponse.failure("Departman bulunamadı."));
	}

	@Override
	@Transactional
	public ServiceResponse<DepartmentDto> create(DepartmentDto dto) {
		log.info("Departman oluşturma | kod={}", dto.getCode());
		if (departmentRepository.findByCodeIgnoreCase(dto.getCode()).isPresent()) {
			log.warn("Departman oluşturma reddedildi | kod çakışması kod={}", dto.getCode());
			return ServiceResponse.failure("Bu kod ile kayıtlı departman zaten var.");
		}
		Department saved = departmentRepository.save(departmentMapper.toNewEntity(dto));
		return ServiceResponse.successEntity(departmentMapper.toDto(saved));
	}

	@Override
	@Transactional
	public ServiceResponse<DepartmentDto> update(Long id, DepartmentDto dto) {
		log.info("Departman güncelleme | id={}", id);
		Optional<Department> existingOpt = departmentRepository.findById(id);
		if (existingOpt.isEmpty()) {
			return ServiceResponse.failure("Güncellenecek departman bulunamadı.");
		}
		Optional<Department> otherWithCode = departmentRepository.findByCodeIgnoreCase(dto.getCode());
		if (otherWithCode.isPresent() && !otherWithCode.get().getId().equals(id)) {
			log.warn("Departman güncelleme reddedildi | kod çakışması kod={}", dto.getCode());
			return ServiceResponse.failure("Bu kod başka bir departmana ait.");
		}
		Department existing = existingOpt.get();
		departmentMapper.copyToEntity(dto, existing);
		Department saved = departmentRepository.save(existing);
		return ServiceResponse.successEntity(departmentMapper.toDto(saved));
	}

	@Override
	@Transactional
	public ServiceResponse<DepartmentDto> toggleActive(Long id) {
		log.info("Departman aktiflik değiştirme | id={}", id);
		return departmentRepository.findById(id)
				.map(dep -> {
					dep.setActive(!dep.isActive());
					departmentRepository.save(dep);
					String msg = dep.isActive() ? "Departman aktifleştirildi." : "Departman pasifleştirildi.";
					log.info("{} | id={}", msg, id);
					return ServiceResponse.<DepartmentDto>successMessage(msg);
				})
				.orElseGet(() -> ServiceResponse.failure("Departman bulunamadı."));
	}
}
