package com.example.hrms.controller.api;

import com.example.hrms.common.dto.ServiceResponse;
import com.example.hrms.dto.LeaveRequestDto;
import com.example.hrms.security.AuthUtils;
import com.example.hrms.service.ILeaveService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/leaves")
@RequiredArgsConstructor
@Tag(name = "İzin API", description = "İzin talebi listeleme ve onay/ret uçları")
public class LeaveApiController {

    private final ILeaveService leaveService;

    @GetMapping
    @Operation(summary = "Sayfalı izin talepleri (durum + çalışan adı filtresi)")
    public ResponseEntity<ServiceResponse<LeaveRequestDto>> list(
            @PageableDefault(size = 10, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String keyword) {
        ServiceResponse<LeaveRequestDto> body = leaveService.findPage(pageable, status, keyword);
        ApiResponseSupport.attachCurrentUser(body);
        return ResponseEntity.ok(body);
    }

    @PostMapping("/{id}/approve")
    @Operation(summary = "İzin talebini onayla")
    public ResponseEntity<ServiceResponse<LeaveRequestDto>> approve(@PathVariable Long id) {
        var principal = AuthUtils.currentPrincipal().orElse(null);
        if (principal == null) {
            return ResponseEntity.status(HttpStatus.UNPROCESSABLE_CONTENT)
                    .body(ServiceResponse.failure("Onaylayıcı çalışan bilgisi bulunamadı."));
        }
        ServiceResponse<LeaveRequestDto> body = leaveService.approveLeaveRequest(
                id, "APPROVED", null, principal.getSystemRole(), principal.getEmployeeId());
        if (!body.isSuccessful())
            return ResponseEntity.status(HttpStatus.UNPROCESSABLE_CONTENT).body(body);
        ApiResponseSupport.attachCurrentUser(body);
        return ResponseEntity.ok(body);
    }

    @PostMapping("/{id}/reject")
    @Operation(summary = "İzin talebini reddet")
    public ResponseEntity<ServiceResponse<LeaveRequestDto>> reject(
            @PathVariable Long id,
            @RequestParam(required = false, defaultValue = "") String reason) {
        var principal = AuthUtils.currentPrincipal().orElse(null);
        if (principal == null) {
            return ResponseEntity.status(HttpStatus.UNPROCESSABLE_CONTENT)
                    .body(ServiceResponse.failure("Onaylayıcı çalışan bilgisi bulunamadı."));
        }
        ServiceResponse<LeaveRequestDto> body = leaveService.approveLeaveRequest(
                id, "REJECTED", reason, principal.getSystemRole(), principal.getEmployeeId());
        if (!body.isSuccessful())
            return ResponseEntity.status(HttpStatus.UNPROCESSABLE_CONTENT).body(body);
        ApiResponseSupport.attachCurrentUser(body);
        return ResponseEntity.ok(body);
    }
}
