package com.example.hrms.repository;

import com.example.hrms.entity.ManagerNotification;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ManagerNotificationRepository extends GenericRepository<ManagerNotification> {

    List<ManagerNotification> findByEmployeeIdOrderByCreatedAtDesc(Long employeeId);

    List<ManagerNotification> findByEmployeeIdAndReadFalse(Long employeeId);

    long countByEmployeeIdAndReadFalse(Long employeeId);
}
