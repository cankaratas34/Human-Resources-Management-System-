package com.example.hrms.controller.api;

import com.example.hrms.common.dto.ServiceResponse;
import com.example.hrms.dto.PayslipDto;
import com.example.hrms.service.IPayslipService;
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
@RequestMapping("/api/payslips")
@RequiredArgsConstructor
@Tag(name = "Bordro API")
public class PayslipApiController {

    private final IPayslipService payslipService;

    @GetMapping
    @Operation(summary = "Sayfalı bordro listesi")
    public ResponseEntity<ServiceResponse<PayslipDto>> list(
            @PageableDefault(size = 10, sort = "payPeriodYear", direction = Sort.Direction.DESC) Pageable pageable,
            @RequestParam(required = false) Long employeeId) {
        ServiceResponse<PayslipDto> body = payslipService.findPage(pageable, employeeId);
        ApiResponseSupport.attachCurrentUser(body);
        return ResponseEntity.ok(body);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Bordro detayı")
    public ResponseEntity<ServiceResponse<PayslipDto>> get(@PathVariable Long id) {
        ServiceResponse<PayslipDto> body = payslipService.getById(id);
        ApiResponseSupport.attachCurrentUser(body);
        return ResponseEntity.status(body.isSuccessful() ? HttpStatus.OK : HttpStatus.NOT_FOUND).body(body);
    }

    @PostMapping
    @Operation(summary = "Yeni bordro")
    public ResponseEntity<ServiceResponse<PayslipDto>> create(@Valid @RequestBody PayslipDto dto) {
        ServiceResponse<PayslipDto> body = payslipService.create(dto);
        ApiResponseSupport.attachCurrentUser(body);
        return ResponseEntity.status(body.isSuccessful() ? HttpStatus.CREATED : HttpStatus.BAD_REQUEST).body(body);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Bordro güncelle")
    public ResponseEntity<ServiceResponse<PayslipDto>> update(@PathVariable Long id,
            @Valid @RequestBody PayslipDto dto) {
        ServiceResponse<PayslipDto> body = payslipService.update(id, dto);
        ApiResponseSupport.attachCurrentUser(body);
        return ResponseEntity.status(body.isSuccessful() ? HttpStatus.OK : HttpStatus.BAD_REQUEST).body(body);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Bordro sil")
    public ResponseEntity<ServiceResponse<PayslipDto>> delete(@PathVariable Long id) {
        ServiceResponse<PayslipDto> body = payslipService.deleteById(id);
        ApiResponseSupport.attachCurrentUser(body);
        return ResponseEntity.status(body.isSuccessful() ? HttpStatus.OK : HttpStatus.BAD_REQUEST).body(body);
    }
}
