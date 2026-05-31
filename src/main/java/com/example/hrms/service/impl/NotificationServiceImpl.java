package com.example.hrms.service.impl;

import com.example.hrms.common.dto.PaginationMeta;
import com.example.hrms.common.dto.ServiceResponse;
import com.example.hrms.dto.NotificationDto;
import com.example.hrms.entity.ManagerNotification;
import com.example.hrms.repository.EmployeeRepository;
import com.example.hrms.repository.ManagerNotificationRepository;
import com.example.hrms.service.INotificationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class NotificationServiceImpl implements INotificationService {

    private final ManagerNotificationRepository notificationRepository;
    private final EmployeeRepository employeeRepository;

    @Override
    @Transactional(readOnly = true)
    public ServiceResponse<NotificationDto> findPage(Pageable pageable, Long employeeId, Boolean unreadOnly) {
        Specification<ManagerNotification> spec = (root, q, cb) -> cb.conjunction();
        if (employeeId != null) {
            spec = spec.and((root, q, cb) -> cb.equal(root.get("employee").get("id"), employeeId));
        }
        if (Boolean.TRUE.equals(unreadOnly)) {
            spec = spec.and((root, q, cb) -> cb.isFalse(root.get("read")));
        }
        Page<ManagerNotification> page = notificationRepository.findAll(spec, pageable);
        PaginationMeta meta = PaginationMeta.builder()
                .page(page.getNumber()).size(page.getSize())
                .totalElements(page.getTotalElements()).totalPages(page.getTotalPages())
                .build();
        return ServiceResponse.successList(page.map(this::toDto).getContent(), meta);
    }

    @Override
    @Transactional
    public ServiceResponse<NotificationDto> markRead(Long id) {
        return notificationRepository.findById(id).map(n -> {
            n.setRead(true);
            return ServiceResponse.successEntity(toDto(notificationRepository.save(n)));
        }).orElseGet(() -> ServiceResponse.failure("Bildirim bulunamadı."));
    }

    @Override
    @Transactional
    public ServiceResponse<NotificationDto> markAllRead(Long employeeId) {
        Specification<ManagerNotification> spec =
                (root, q, cb) -> cb.and(
                        cb.equal(root.get("employee").get("id"), employeeId),
                        cb.isFalse(root.get("read"))
                );
        notificationRepository.findAll(spec).forEach(n -> {
            n.setRead(true);
            notificationRepository.save(n);
        });
        return ServiceResponse.successMessage("Tüm bildirimler okundu olarak işaretlendi.");
    }

    @Override
    @Transactional
    public void send(Long employeeId, String message) {
        employeeRepository.findById(employeeId).ifPresentOrElse(
            emp -> {
                notificationRepository.save(ManagerNotification.builder()
                        .employee(emp)
                        .message(message)
                        .build());
                log.debug("Bildirim gönderildi | empId={}", employeeId);
            },
            () -> log.warn("Bildirim gönderilemedi: çalışan bulunamadı | empId={}", employeeId)
        );
    }

    private NotificationDto toDto(ManagerNotification n) {
        return NotificationDto.builder()
                .id(n.getId())
                .employeeId(n.getEmployee().getId())
                .employeeName(n.getEmployee().getFirstName() + " " + n.getEmployee().getLastName())
                .message(n.getMessage())
                .read(n.isRead())
                .createdAt(n.getCreatedAt())
                .build();
    }
}
