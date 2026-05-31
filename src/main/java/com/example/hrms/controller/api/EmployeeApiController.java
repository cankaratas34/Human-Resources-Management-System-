package com.example.hrms.controller.api;

import com.example.hrms.common.dto.ServiceResponse;
import com.example.hrms.dto.EmployeeDto;
import com.example.hrms.service.IEmployeeService;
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

@RestController
@RequestMapping("/api/employees")
@RequiredArgsConstructor
@Tag(name = "Çalışan API", description = "Çalışan CRUD ve sayfalı liste uçları")
public class EmployeeApiController {

	private final IEmployeeService employeeService;

	@GetMapping
	@Operation(summary = "Sayfalı çalışan listesi")
	public ResponseEntity<ServiceResponse<EmployeeDto>> list(
			@PageableDefault(size = 10, sort = "lastName", direction = Sort.Direction.ASC) Pageable pageable,
			@RequestParam(required = false) String keyword) {
		ServiceResponse<EmployeeDto> body = employeeService.findPage(pageable, keyword);
		ApiResponseSupport.attachCurrentUser(body);
		return ResponseEntity.ok(body);
	}

	@GetMapping("/{id}")
	@Operation(summary = "Çalışan detayı")
	public ResponseEntity<ServiceResponse<EmployeeDto>> get(@PathVariable Long id) {
		ServiceResponse<EmployeeDto> body = employeeService.getById(id);
		ApiResponseSupport.attachCurrentUser(body);
		HttpStatus status = body.isSuccessful() ? HttpStatus.OK : HttpStatus.NOT_FOUND;
		return ResponseEntity.status(status).body(body);
	}

	@PostMapping
	@Operation(summary = "Yeni çalışan")
	public ResponseEntity<ServiceResponse<EmployeeDto>> create(@Valid @RequestBody EmployeeDto dto) {
		ServiceResponse<EmployeeDto> body = employeeService.create(dto);
		ApiResponseSupport.attachCurrentUser(body);
		HttpStatus status = body.isSuccessful() ? HttpStatus.CREATED : HttpStatus.BAD_REQUEST;
		return ResponseEntity.status(status).body(body);
	}

	@PutMapping("/{id}")
	@Operation(summary = "Çalışan güncelle")
	public ResponseEntity<ServiceResponse<EmployeeDto>> update(@PathVariable Long id,
			@Valid @RequestBody EmployeeDto dto) {
		ServiceResponse<EmployeeDto> body = employeeService.update(id, dto);
		ApiResponseSupport.attachCurrentUser(body);
		HttpStatus status = body.isSuccessful() ? HttpStatus.OK : HttpStatus.BAD_REQUEST;
		return ResponseEntity.status(status).body(body);
	}

	@DeleteMapping("/{id}")
	@Operation(summary = "Çalışanı aktif/pasif yap")
	public ResponseEntity<ServiceResponse<EmployeeDto>> toggleActive(@PathVariable Long id) {
		ServiceResponse<EmployeeDto> body = employeeService.toggleActive(id);
		ApiResponseSupport.attachCurrentUser(body);
		HttpStatus status = body.isSuccessful() ? HttpStatus.OK : HttpStatus.BAD_REQUEST;
		return ResponseEntity.status(status).body(body);
	}
}
