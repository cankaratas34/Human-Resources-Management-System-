package com.example.hrms.controller.api;

import com.example.hrms.common.dto.ServiceResponse;
import com.example.hrms.dto.DepartmentDto;
import com.example.hrms.repository.DepartmentRepository;
import com.example.hrms.service.IDepartmentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/departments")
@RequiredArgsConstructor
@Tag(name = "Departman API", description = "Departman CRUD ve sayfalı liste uçları")
public class DepartmentApiController {

	private final IDepartmentService departmentService;
	private final DepartmentRepository departmentRepository;
	private final com.example.hrms.repository.EmployeeRepository employeeRepository;

	@GetMapping
	@Operation(summary = "Sayfalı departman listesi", description = "İsteğe bağlı anahtar kelime ile filtreler.")
	public ResponseEntity<ServiceResponse<DepartmentDto>> list(
			@PageableDefault(size = 10, sort = "code", direction = Sort.Direction.ASC) Pageable pageable,
			@RequestParam(required = false) String keyword) {
		ServiceResponse<DepartmentDto> body = departmentService.findPage(pageable, keyword);
		ApiResponseSupport.attachCurrentUser(body);
		return ResponseEntity.ok(body);
	}

	@GetMapping("/{id}")
	@Operation(summary = "Departman detayı")
	public ResponseEntity<ServiceResponse<DepartmentDto>> get(@PathVariable Long id) {
		ServiceResponse<DepartmentDto> body = departmentService.getById(id);
		ApiResponseSupport.attachCurrentUser(body);
		HttpStatus status = body.isSuccessful() ? HttpStatus.OK : HttpStatus.NOT_FOUND;
		return ResponseEntity.status(status).body(body);
	}

	@PostMapping
	@Operation(summary = "Yeni departman")
	public ResponseEntity<ServiceResponse<DepartmentDto>> create(@Valid @RequestBody DepartmentDto dto) {
		ServiceResponse<DepartmentDto> body = departmentService.create(dto);
		ApiResponseSupport.attachCurrentUser(body);
		HttpStatus status = body.isSuccessful() ? HttpStatus.CREATED : HttpStatus.BAD_REQUEST;
		return ResponseEntity.status(status).body(body);
	}

	@PutMapping("/{id}")
	@Operation(summary = "Departman güncelle")
	public ResponseEntity<ServiceResponse<DepartmentDto>> update(@PathVariable Long id,
			@Valid @RequestBody DepartmentDto dto) {
		ServiceResponse<DepartmentDto> body = departmentService.update(id, dto);
		ApiResponseSupport.attachCurrentUser(body);
		HttpStatus status = body.isSuccessful() ? HttpStatus.OK : HttpStatus.BAD_REQUEST;
		return ResponseEntity.status(status).body(body);
	}

	@DeleteMapping("/{id}")
	@Operation(summary = "Departmanı aktif/pasif yap")
	public ResponseEntity<ServiceResponse<DepartmentDto>> toggleActive(@PathVariable Long id) {
		ServiceResponse<DepartmentDto> body = departmentService.toggleActive(id);
		ApiResponseSupport.attachCurrentUser(body);
		HttpStatus status = body.isSuccessful() ? HttpStatus.OK : HttpStatus.BAD_REQUEST;
		return ResponseEntity.status(status).body(body);
	}

	@GetMapping("/{id}/manager")
	@Operation(summary = "Departman yöneticisi")
	public ResponseEntity<Map<String, Object>> getManager(@PathVariable Long id) {
		if (!departmentRepository.existsById(id)) {
			return ResponseEntity.notFound().build();
		}
		Map<String, Object> result = new java.util.LinkedHashMap<>();
		employeeRepository.findActiveManagerByDepartment(id).ifPresentOrElse(
				m -> {
					result.put("managerId", m.getId());
					result.put("managerName", m.getFirstName() + " " + m.getLastName());
				},
				() -> {
					result.put("managerId", null);
					result.put("managerName", null);
				}
		);
		return ResponseEntity.ok(result);
	}
}
