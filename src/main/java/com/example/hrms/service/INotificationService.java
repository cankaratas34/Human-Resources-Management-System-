package com.example.hrms.service;

import com.example.hrms.common.dto.ServiceResponse;
import com.example.hrms.dto.NotificationDto;
import org.springframework.data.domain.Pageable;

public interface INotificationService {
    ServiceResponse<NotificationDto> findPage(Pageable pageable, Long employeeId, Boolean unreadOnly);
    ServiceResponse<NotificationDto> markRead(Long id);
    ServiceResponse<NotificationDto> markAllRead(Long employeeId);
    void send(Long employeeId, String message);
}
