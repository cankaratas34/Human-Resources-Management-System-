package com.example.hrms.controller.api;

import com.example.hrms.common.dto.ServiceResponse;
import com.example.hrms.dto.ExpenseDto;
import com.example.hrms.security.AuthenticatedUser;
import com.example.hrms.service.IExpenseService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/expenses")
@RequiredArgsConstructor
@Tag(name = "Harcama API", description = "Harcama talep, onay ve sayfalı liste uçları")
public class ExpenseApiController {

    private final IExpenseService expenseService;

    @GetMapping
    @Operation(summary = "Sayfalı harcama listesi (durum + kategori + çalışan adı filtresi)")
    public ResponseEntity<ServiceResponse<ExpenseDto>> list(
            @PageableDefault(size = 10, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String keyword) {
        ServiceResponse<ExpenseDto> body = expenseService.findPage(status, category, keyword, pageable);
        ApiResponseSupport.attachCurrentUser(body);
        return ResponseEntity.ok(body);
    }

    @PostMapping
    @Operation(summary = "Yeni harcama talebi oluştur (oturum açan çalışan için)")
    public ResponseEntity<ServiceResponse<ExpenseDto>> submit(
            @AuthenticationPrincipal AuthenticatedUser principal,
            @Valid @RequestBody ExpenseDto dto) {
        if (principal == null)
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(ServiceResponse.failure("Oturum açılmamış."));
        ServiceResponse<ExpenseDto> body = expenseService.createExpense(
                dto, principal.getSystemRole(), principal.getEmployeeId());
        if (!body.isSuccessful())
            return ResponseEntity.badRequest().body(body);
        ApiResponseSupport.attachCurrentUser(body);
        return ResponseEntity.status(HttpStatus.CREATED).body(body);
    }

    @PostMapping("/{id}/approve")
    @Operation(summary = "Harcamayı onayla")
    public ResponseEntity<ServiceResponse<ExpenseDto>> approve(
            @PathVariable Long id,
            @AuthenticationPrincipal AuthenticatedUser principal) {
        if (principal == null)
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(ServiceResponse.failure("Oturum açılmamış."));
        ServiceResponse<ExpenseDto> body = expenseService.approveExpense(
                id, "APPROVED", null, principal.getSystemRole(), principal.getEmployeeId());
        if (!body.isSuccessful())
            return ResponseEntity.status(HttpStatus.UNPROCESSABLE_CONTENT).body(body);
        ApiResponseSupport.attachCurrentUser(body);
        return ResponseEntity.ok(body);
    }

    @PostMapping("/{id}/reject")
    @Operation(summary = "Harcamayı reddet")
    public ResponseEntity<ServiceResponse<ExpenseDto>> reject(
            @PathVariable Long id,
            @AuthenticationPrincipal AuthenticatedUser principal,
            @RequestParam(required = false) String reason) {
        if (principal == null)
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(ServiceResponse.failure("Oturum açılmamış."));
        ServiceResponse<ExpenseDto> body = expenseService.approveExpense(
                id, "REJECTED", reason, principal.getSystemRole(), principal.getEmployeeId());
        if (!body.isSuccessful())
            return ResponseEntity.status(HttpStatus.UNPROCESSABLE_CONTENT).body(body);
        ApiResponseSupport.attachCurrentUser(body);
        return ResponseEntity.ok(body);
    }

    @PostMapping("/{id}/reimburse")
    @Operation(summary = "Harcamayı ödendi olarak işaretle")
    public ResponseEntity<ServiceResponse<ExpenseDto>> reimburse(@PathVariable Long id) {
        try {
            expenseService.markReimbursed(id);
            ServiceResponse<ExpenseDto> body = ServiceResponse.successMessage("Harcama ödendi olarak işaretlendi.");
            ApiResponseSupport.attachCurrentUser(body);
            return ResponseEntity.ok(body);
        } catch (jakarta.persistence.EntityNotFoundException e) {
            return ResponseEntity.badRequest().body(ServiceResponse.failure(e.getMessage()));
        }
    }
}
