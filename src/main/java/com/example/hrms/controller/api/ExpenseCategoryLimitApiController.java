package com.example.hrms.controller.api;

import com.example.hrms.common.dto.ServiceResponse;
import com.example.hrms.dto.ExpenseCategoryLimitDto;
import com.example.hrms.service.IExpenseCategoryLimitService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/expense-limits")
@RequiredArgsConstructor
public class ExpenseCategoryLimitApiController {

    private final IExpenseCategoryLimitService limitService;

    @GetMapping
    public ResponseEntity<ServiceResponse<ExpenseCategoryLimitDto>> list(
            @PageableDefault(size = 50) Pageable pageable,
            @RequestParam(required = false) String role) {
        ServiceResponse<ExpenseCategoryLimitDto> body = limitService.findPage(pageable, role);
        ApiResponseSupport.attachCurrentUser(body);
        return ResponseEntity.ok(body);
    }

    @PutMapping("/{id}")
    public ResponseEntity<ServiceResponse<ExpenseCategoryLimitDto>> update(
            @PathVariable Long id,
            @RequestBody ExpenseCategoryLimitDto dto) {
        ServiceResponse<ExpenseCategoryLimitDto> body = limitService.update(id, dto);
        ApiResponseSupport.attachCurrentUser(body);
        return ResponseEntity.ok(body);
    }
}
