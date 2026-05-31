package com.example.hrms.controller.api;

import com.example.hrms.common.dto.ServiceResponse;
import com.example.hrms.dto.PerformanceReviewDto;
import com.example.hrms.security.AuthenticatedUser;
import com.example.hrms.service.IPerformanceService;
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
@RequestMapping("/api/performance")
@RequiredArgsConstructor
@Tag(name = "Performans API", description = "Performans değerlendirme ve sayfalı liste uçları")
public class PerformanceApiController {

    private final IPerformanceService performanceService;

    @GetMapping
    @Operation(summary = "Sayfalı performans değerlendirme listesi (çalışan/değerlendirici adı filtresi)")
    public ResponseEntity<ServiceResponse<PerformanceReviewDto>> list(
            @PageableDefault(size = 10, sort = "reviewDate", direction = Sort.Direction.DESC) Pageable pageable,
            @RequestParam(required = false) String keyword) {
        ServiceResponse<PerformanceReviewDto> body = performanceService.findPage(keyword, pageable);
        ApiResponseSupport.attachCurrentUser(body);
        return ResponseEntity.ok(body);
    }

    @PostMapping
    @Operation(summary = "Yeni performans değerlendirmesi oluştur")
    public ResponseEntity<ServiceResponse<PerformanceReviewDto>> create(
            @AuthenticationPrincipal AuthenticatedUser principal,
            @Valid @RequestBody PerformanceReviewDto dto) {
        if (principal == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(ServiceResponse.failure("Oturum açılmamış."));
        }
        ServiceResponse<PerformanceReviewDto> body =
                performanceService.createPerformanceReview(dto, principal.getSystemRole(), principal.getEmployeeId());
        ApiResponseSupport.attachCurrentUser(body);
        HttpStatus status = body.isSuccessful() ? HttpStatus.CREATED : HttpStatus.BAD_REQUEST;
        return ResponseEntity.status(status).body(body);
    }
}
