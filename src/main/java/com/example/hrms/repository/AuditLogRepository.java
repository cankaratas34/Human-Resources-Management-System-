package com.example.hrms.repository;

import com.example.hrms.entity.AuditLog;
import org.springframework.stereotype.Repository;

@Repository
public interface AuditLogRepository extends GenericRepository<AuditLog> {
}
