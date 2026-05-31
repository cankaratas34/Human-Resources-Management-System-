package com.example.hrms.bootstrap;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.JdbcTemplate;

@Slf4j
@Configuration(proxyBeanMethods = false)
@RequiredArgsConstructor
public class SchemaFixer {

    private final JdbcTemplate jdbcTemplate;

    @Bean
    @Order(-100)
    CommandLineRunner dropLegacyConstraints() {
        return args -> {
            try {
                jdbcTemplate.execute(
                    "IF EXISTS (SELECT 1 FROM sys.check_constraints " +
                    "WHERE name = 'CHK_Proj_Status' AND parent_object_id = OBJECT_ID('projects')) " +
                    "ALTER TABLE projects DROP CONSTRAINT CHK_Proj_Status"
                );
                log.info("CHK_Proj_Status kısıtı kaldırıldı (veya zaten yoktu).");
            } catch (Exception e) {
                log.warn("CHK_Proj_Status kısıtı kaldırılamadı: {}", e.getMessage());
            }
            try {
                jdbcTemplate.execute(
                    "IF EXISTS (SELECT 1 FROM sys.check_constraints " +
                    "WHERE name = 'CHK_LeaveBal_Type' AND parent_object_id = OBJECT_ID('leave_balances')) " +
                    "ALTER TABLE leave_balances DROP CONSTRAINT CHK_LeaveBal_Type"
                );
                log.info("CHK_LeaveBal_Type kısıtı kaldırıldı (veya zaten yoktu).");
            } catch (Exception e) {
                log.warn("CHK_LeaveBal_Type kısıtı kaldırılamadı: {}", e.getMessage());
            }

            try {
                jdbcTemplate.execute(
                    "IF EXISTS (SELECT 1 FROM sys.check_constraints " +
                    "WHERE name = 'CHK_Leave_Type' AND parent_object_id = OBJECT_ID('leave_requests')) " +
                    "ALTER TABLE leave_requests DROP CONSTRAINT CHK_Leave_Type"
                );
                log.info("CHK_Leave_Type kısıtı kaldırıldı (veya zaten yoktu).");
            } catch (Exception e) {
                log.warn("CHK_Leave_Type kısıtı kaldırılamadı: {}", e.getMessage());
            }
            try {
                jdbcTemplate.execute(
                    "IF NOT EXISTS (SELECT 1 FROM sys.check_constraints " +
                    "WHERE name = 'CHK_Leave_Type' AND parent_object_id = OBJECT_ID('leave_requests')) " +
                    "ALTER TABLE leave_requests ADD CONSTRAINT CHK_Leave_Type " +
                    "CHECK (leave_type IN (N'Yıllık', N'Hastalık', N'Mazeret', N'Ücretsiz'))"
                );
                log.info("CHK_Leave_Type kısıtı güncellendi (Türkçe kısa değerler).");
            } catch (Exception e) {
                log.warn("CHK_Leave_Type kısıtı oluşturulamadı: {}", e.getMessage());
            }
        };
    }
}
