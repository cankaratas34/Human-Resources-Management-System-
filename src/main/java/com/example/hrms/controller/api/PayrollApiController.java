package com.example.hrms.controller.api;

import com.example.hrms.dto.PayrollResponse;
import com.example.hrms.security.AuthenticatedUser;
import com.example.hrms.service.IPayrollService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/payroll")
@RequiredArgsConstructor
@Tag(name = "Bordro API", description = "Aylık bordro hesaplama uçları")
public class PayrollApiController {

    private final IPayrollService payrollService;

    @GetMapping
    @Operation(summary = "Aylık bordro listesi", description = "Tüm aktif çalışanlar için aylık bordro hesaplar. Sadece HR_ADMIN ve HR_MANAGER erişebilir.")
    public ResponseEntity<?> monthly(
            @RequestParam int month,
            @RequestParam(required = false) Integer year,
            @AuthenticationPrincipal AuthenticatedUser principal) {
        if (principal == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        String role = principal.getSystemRole();
        if (!"HR_ADMIN".equals(role) && !"HR_MANAGER".equals(role)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }
        int resolvedYear = year != null ? year : LocalDate.now().getYear();
        List<PayrollResponse> result = payrollService.calculateMonthlyPayroll(month, resolvedYear);
        return ResponseEntity.ok(result);
    }
}
