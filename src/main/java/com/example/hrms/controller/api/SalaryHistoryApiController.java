package com.example.hrms.controller.api;

import com.example.hrms.common.dto.ServiceResponse;
import com.example.hrms.dto.SalaryHistoryDto;
import com.example.hrms.service.ISalaryHistoryService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/salary-history")
@RequiredArgsConstructor
@Tag(name = "Maaş Geçmişi API")
public class SalaryHistoryApiController {

    private final ISalaryHistoryService salaryHistoryService;

    @GetMapping
    @Operation(summary = "Sayfalı maaş geçmişi listesi")
    public ResponseEntity<ServiceResponse<SalaryHistoryDto>> list(
            @PageableDefault(size = 10, sort = "effectiveDate", direction = Sort.Direction.DESC) Pageable pageable,
            @RequestParam(required = false) Long employeeId) {
        ServiceResponse<SalaryHistoryDto> body = salaryHistoryService.findPage(pageable, employeeId);
        ApiResponseSupport.attachCurrentUser(body);
        return ResponseEntity.ok(body);
    }

    @GetMapping("/employee/{employeeId}")
    @Operation(summary = "Çalışanın tüm maaş geçmişi")
    public ResponseEntity<ServiceResponse<SalaryHistoryDto>> byEmployee(@PathVariable Long employeeId) {
        ServiceResponse<SalaryHistoryDto> body = salaryHistoryService.getByEmployee(employeeId);
        ApiResponseSupport.attachCurrentUser(body);
        return ResponseEntity.ok(body);
    }
}
