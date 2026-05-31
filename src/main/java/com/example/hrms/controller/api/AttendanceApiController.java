package com.example.hrms.controller.api;

import com.example.hrms.common.dto.ServiceResponse;
import com.example.hrms.dto.AttendanceDto;
import com.example.hrms.entity.Attendance;
import com.example.hrms.security.AuthenticatedUser;
import com.example.hrms.service.IAttendanceService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.Optional;

@RestController
@RequestMapping("/api/attendance")
@RequiredArgsConstructor
@Tag(name = "Devam Takibi API", description = "Devam giriş/çıkış ve sayfalı liste uçları")
public class AttendanceApiController {

    private final IAttendanceService attendanceService;

    @GetMapping
    @Operation(summary = "Sayfalı devam listesi (tarih + çalışan adı filtresi)")
    public ResponseEntity<ServiceResponse<AttendanceDto>> list(
            @PageableDefault(size = 10, sort = "workDate", direction = Sort.Direction.DESC) Pageable pageable,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam(required = false) String keyword) {
        if (date == null) date = LocalDate.now();
        ServiceResponse<AttendanceDto> body = attendanceService.findPage(date, keyword, pageable);
        ApiResponseSupport.attachCurrentUser(body);
        return ResponseEntity.ok(body);
    }

    @GetMapping("/me/today")
    @Operation(summary = "Giriş yapan kullanıcının bugünkü devam kaydı")
    public ResponseEntity<ServiceResponse<AttendanceDto>> myToday(
            @AuthenticationPrincipal AuthenticatedUser principal) {
        if (principal == null) {
            return ResponseEntity.ok(ServiceResponse.failure("Oturum açılmamış."));
        }
        Optional<Attendance> opt = attendanceService.getTodayAttendance(principal.getEmployeeId());
        ServiceResponse<AttendanceDto> body = opt
                .map(a -> ServiceResponse.successEntity(toDto(a)))
                .orElseGet(() -> ServiceResponse.successMessage("Bugün kayıt yok."));
        ApiResponseSupport.attachCurrentUser(body);
        return ResponseEntity.ok(body);
    }

    @PostMapping("/check-in")
    @Operation(summary = "Giriş yap (oturum açan çalışan için)")
    public ResponseEntity<ServiceResponse<AttendanceDto>> checkIn(
            @AuthenticationPrincipal AuthenticatedUser principal) {
        if (principal == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(ServiceResponse.failure("Oturum açılmamış."));
        }
        try {
            Attendance a = attendanceService.checkIn(principal.getEmployeeId(), "NORMAL");
            ServiceResponse<AttendanceDto> body = ServiceResponse.successEntity(toDto(a));
            body.setMessage("Giriş kaydedildi.");
            ApiResponseSupport.attachCurrentUser(body);
            return ResponseEntity.ok(body);
        } catch (EntityNotFoundException e) {
            return ResponseEntity.badRequest().body(ServiceResponse.failure(e.getMessage()));
        }
    }

    @PostMapping("/check-out")
    @Operation(summary = "Çıkış yap (oturum açan çalışan için)")
    public ResponseEntity<ServiceResponse<AttendanceDto>> checkOut(
            @AuthenticationPrincipal AuthenticatedUser principal) {
        if (principal == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(ServiceResponse.failure("Oturum açılmamış."));
        }
        try {
            Attendance a = attendanceService.checkOut(principal.getEmployeeId());
            ServiceResponse<AttendanceDto> body = ServiceResponse.successEntity(toDto(a));
            body.setMessage("Çıkış kaydedildi.");
            ApiResponseSupport.attachCurrentUser(body);
            return ResponseEntity.ok(body);
        } catch (EntityNotFoundException e) {
            return ResponseEntity.badRequest().body(ServiceResponse.failure(e.getMessage()));
        }
    }

    private AttendanceDto toDto(Attendance a) {
        return AttendanceDto.builder()
                .id(a.getId())
                .employeeId(a.getEmployee().getId())
                .employeeFullName(a.getEmployee().getFirstName() + " " + a.getEmployee().getLastName())
                .workDate(a.getWorkDate())
                .checkIn(a.getClockIn() != null ? a.getClockIn().toLocalTime() : null)
                .checkOut(a.getClockOut() != null ? a.getClockOut().toLocalTime() : null)
                .status(a.getStatus())
                .build();
    }
}
