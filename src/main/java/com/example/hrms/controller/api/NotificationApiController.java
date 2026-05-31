package com.example.hrms.controller.api;

import com.example.hrms.common.dto.ServiceResponse;
import com.example.hrms.dto.NotificationDto;
import com.example.hrms.service.INotificationService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/notifications")
@RequiredArgsConstructor
public class NotificationApiController {

    private final INotificationService notificationService;

    @GetMapping
    public ResponseEntity<ServiceResponse<NotificationDto>> list(
            @PageableDefault(size = 20) Pageable pageable,
            @RequestParam(required = false) Long employeeId,
            @RequestParam(required = false) Boolean unreadOnly) {
        ServiceResponse<NotificationDto> body = notificationService.findPage(pageable, employeeId, unreadOnly);
        ApiResponseSupport.attachCurrentUser(body);
        return ResponseEntity.ok(body);
    }

    @PatchMapping("/{id}/read")
    public ResponseEntity<ServiceResponse<NotificationDto>> markRead(@PathVariable Long id) {
        ServiceResponse<NotificationDto> body = notificationService.markRead(id);
        ApiResponseSupport.attachCurrentUser(body);
        return ResponseEntity.ok(body);
    }

    @PatchMapping("/read-all")
    public ResponseEntity<ServiceResponse<NotificationDto>> markAllRead(@RequestParam Long employeeId) {
        ServiceResponse<NotificationDto> body = notificationService.markAllRead(employeeId);
        ApiResponseSupport.attachCurrentUser(body);
        return ResponseEntity.ok(body);
    }
}
