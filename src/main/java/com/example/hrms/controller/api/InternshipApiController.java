package com.example.hrms.controller.api;

import com.example.hrms.common.dto.ServiceResponse;
import com.example.hrms.dto.InternshipDto;
import com.example.hrms.service.IInternshipService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/internships")
@RequiredArgsConstructor
@Tag(name = "Staj API")
public class InternshipApiController {

    private final IInternshipService internshipService;

    @GetMapping
    @Operation(summary = "Sayfalı staj listesi")
    public ResponseEntity<ServiceResponse<InternshipDto>> list(
            @PageableDefault(size = 10, sort = "startDate", direction = Sort.Direction.DESC) Pageable pageable,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String status) {
        ServiceResponse<InternshipDto> body = internshipService.findPage(pageable, keyword, status);
        ApiResponseSupport.attachCurrentUser(body);
        return ResponseEntity.ok(body);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Staj detayı")
    public ResponseEntity<ServiceResponse<InternshipDto>> get(@PathVariable Long id) {
        ServiceResponse<InternshipDto> body = internshipService.getById(id);
        ApiResponseSupport.attachCurrentUser(body);
        return ResponseEntity.status(body.isSuccessful() ? HttpStatus.OK : HttpStatus.NOT_FOUND).body(body);
    }

    @PostMapping
    @Operation(summary = "Yeni staj kaydı")
    public ResponseEntity<ServiceResponse<InternshipDto>> create(@Valid @RequestBody InternshipDto dto) {
        ServiceResponse<InternshipDto> body = internshipService.create(dto);
        ApiResponseSupport.attachCurrentUser(body);
        return ResponseEntity.status(body.isSuccessful() ? HttpStatus.CREATED : HttpStatus.BAD_REQUEST).body(body);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Staj güncelle")
    public ResponseEntity<ServiceResponse<InternshipDto>> update(@PathVariable Long id,
            @Valid @RequestBody InternshipDto dto) {
        ServiceResponse<InternshipDto> body = internshipService.update(id, dto);
        ApiResponseSupport.attachCurrentUser(body);
        return ResponseEntity.status(body.isSuccessful() ? HttpStatus.OK : HttpStatus.BAD_REQUEST).body(body);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Staj kaydı sil")
    public ResponseEntity<ServiceResponse<InternshipDto>> delete(@PathVariable Long id) {
        ServiceResponse<InternshipDto> body = internshipService.deleteById(id);
        ApiResponseSupport.attachCurrentUser(body);
        return ResponseEntity.status(body.isSuccessful() ? HttpStatus.OK : HttpStatus.BAD_REQUEST).body(body);
    }
}
