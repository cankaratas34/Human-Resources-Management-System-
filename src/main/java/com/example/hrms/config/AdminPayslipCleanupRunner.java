package com.example.hrms.config;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "app.init.cleanup-admin-payslips", havingValue = "true")
public class AdminPayslipCleanupRunner implements CommandLineRunner {

    private final JdbcTemplate jdbcTemplate;

    @Override
    public void run(String... args) {
        int deleted = jdbcTemplate.update("""
            DELETE FROM payslips
            WHERE employee_id IN (
                SELECT e.id FROM employees e
                JOIN users u ON e.user_id = u.id
                WHERE u.role = 'HR_ADMIN'
            )
            """);
        log.info("[Init] HR_ADMIN çalışanlarına ait {} bordro silindi.", deleted);
    }
}
