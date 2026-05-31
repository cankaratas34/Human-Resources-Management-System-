package com.example.hrms.controller.api;

import com.example.hrms.common.dto.ServiceResponse;
import com.example.hrms.dto.ShiftAssignmentDto;
import com.example.hrms.dto.ShiftDto;
import com.example.hrms.service.IShiftService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/shifts")
@RequiredArgsConstructor
@Tag(name = "Vardiyalar API", description = "Vardiya tanımlama ve atama uçları")
public class ShiftApiController {

    private final IShiftService shiftService;

    @GetMapping
    @Operation(summary = "Sayfalı vardiya listesi (ad filtresi + iş türü + aktiflik)")
    public ResponseEntity<ServiceResponse<ShiftDto>> list(
            @PageableDefault(size = 10, sort = "name", direction = Sort.Direction.ASC) Pageable pageable,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false, defaultValue = "ALL") String workType,
            @RequestParam(required = false) Boolean active) {
        ServiceResponse<ShiftDto> body = shiftService.findPage(keyword, workType, active, pageable);
        ApiResponseSupport.attachCurrentUser(body);
        return ResponseEntity.ok(body);
    }

    @PostMapping
    @Operation(summary = "Yeni vardiya oluştur")
    public ResponseEntity<ServiceResponse<ShiftDto>> create(@RequestBody ShiftDto dto) {
        ServiceResponse<ShiftDto> body = shiftService.createShift(dto);
        ApiResponseSupport.attachCurrentUser(body);
        return ResponseEntity.status(body.isSuccessful() ? HttpStatus.CREATED : HttpStatus.BAD_REQUEST).body(body);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Vardiya güncelle")
    public ResponseEntity<ServiceResponse<ShiftDto>> update(
            @PathVariable Long id,
            @RequestBody ShiftDto dto) {
        ServiceResponse<ShiftDto> body = shiftService.updateShift(id, dto);
        ApiResponseSupport.attachCurrentUser(body);
        return ResponseEntity.ok(body);
    }

    @PatchMapping("/{id}/toggle-active")
    @Operation(summary = "Vardiya aktif/pasif durumunu değiştir")
    public ResponseEntity<ServiceResponse<ShiftDto>> toggleActive(@PathVariable Long id) {
        ServiceResponse<ShiftDto> body = shiftService.toggleActive(id);
        ApiResponseSupport.attachCurrentUser(body);
        return ResponseEntity.ok(body);
    }

    @GetMapping("/{id}/assignments")
    @Operation(summary = "Vardiyaya atanmış çalışanlar")
    public ResponseEntity<ServiceResponse<ShiftAssignmentDto>> assignments(@PathVariable Long id) {
        ServiceResponse<ShiftAssignmentDto> body = shiftService.getShiftAssignments(id);
        return ResponseEntity.ok(body);
    }

    @PostMapping("/{id}/assignments")
    @Operation(summary = "Çalışanı vardiyaya ata")
    public ResponseEntity<ServiceResponse<ShiftAssignmentDto>> assign(
            @PathVariable Long id,
            @RequestBody ShiftAssignmentDto dto) {
        ServiceResponse<ShiftAssignmentDto> body = shiftService.assignToShift(id, dto);
        return ResponseEntity.status(body.isSuccessful() ? HttpStatus.CREATED : HttpStatus.BAD_REQUEST).body(body);
    }

    @DeleteMapping("/assignments/{assignmentId}")
    @Operation(summary = "Vardiya atamasını kaldır")
    public ResponseEntity<ServiceResponse<ShiftAssignmentDto>> removeAssignment(@PathVariable Long assignmentId) {
        ServiceResponse<ShiftAssignmentDto> body = shiftService.removeShiftAssignment(assignmentId);
        return ResponseEntity.ok(body);
    }
}
