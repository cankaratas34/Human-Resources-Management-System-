package com.example.hrms.controller.api;

import com.example.hrms.common.dto.ServiceResponse;
import com.example.hrms.dto.RoleDto;
import com.example.hrms.service.IRoleService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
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
@RequestMapping("/api/roles")
@RequiredArgsConstructor
@Tag(name = "Rol API", description = "Rol/Pozisyon CRUD ve sayfalı liste uçları")
public class RoleApiController {

    private final IRoleService roleService;

    @GetMapping
    @Operation(summary = "Sayfalı rol listesi")
    public ResponseEntity<ServiceResponse<RoleDto>> list(
            @PageableDefault(size = 10, sort = "title", direction = Sort.Direction.ASC) Pageable pageable,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Long departmentId) {
        ServiceResponse<RoleDto> body = roleService.findPage(pageable, keyword, departmentId);
        ApiResponseSupport.attachCurrentUser(body);
        return ResponseEntity.ok(body);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Rol detayı")
    public ResponseEntity<ServiceResponse<RoleDto>> get(@PathVariable Long id) {
        ServiceResponse<RoleDto> body = roleService.getById(id);
        ApiResponseSupport.attachCurrentUser(body);
        HttpStatus status = body.isSuccessful() ? HttpStatus.OK : HttpStatus.NOT_FOUND;
        return ResponseEntity.status(status).body(body);
    }

    @PostMapping
    @Operation(summary = "Yeni rol")
    public ResponseEntity<ServiceResponse<RoleDto>> create(@RequestBody RoleDto dto) {
        ServiceResponse<RoleDto> body = roleService.create(dto);
        ApiResponseSupport.attachCurrentUser(body);
        HttpStatus status = body.isSuccessful() ? HttpStatus.CREATED : HttpStatus.BAD_REQUEST;
        return ResponseEntity.status(status).body(body);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Rol güncelle")
    public ResponseEntity<ServiceResponse<RoleDto>> update(
            @PathVariable Long id, @RequestBody RoleDto dto) {
        ServiceResponse<RoleDto> body = roleService.update(id, dto);
        ApiResponseSupport.attachCurrentUser(body);
        HttpStatus status = body.isSuccessful() ? HttpStatus.OK : HttpStatus.BAD_REQUEST;
        return ResponseEntity.status(status).body(body);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Rol sil")
    public ResponseEntity<ServiceResponse<RoleDto>> delete(@PathVariable Long id) {
        ServiceResponse<RoleDto> body = roleService.deleteById(id);
        ApiResponseSupport.attachCurrentUser(body);
        HttpStatus status = body.isSuccessful() ? HttpStatus.OK : HttpStatus.BAD_REQUEST;
        return ResponseEntity.status(status).body(body);
    }
}
