package com.example.hrms.bootstrap;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

@Slf4j
@Component
@Order(2)
@RequiredArgsConstructor
public class ExpenseCategorySeeder implements CommandLineRunner {

    private final JdbcTemplate jdbcTemplate;

    @Value("${app.init.seed-expense-categories:false}")
    private boolean enabled;

    private static final String[] ROLES = {"EMPLOYEE", "MANAGER", "HR_MANAGER"};

    private static final Object[][] CATEGORIES = {
        {"Diğer",     new BigDecimal("1000.00")},
        {"Eğitim",    new BigDecimal("5000.00")},
        {"Ekipman",   new BigDecimal("2000.00")},
        {"Konferans", new BigDecimal("7500.00")},
        {"Ulaşım",    new BigDecimal("7500.00")},
        {"Yemek",     new BigDecimal("500.00")},
    };

    @Override
    public void run(String... args) {
        if (!enabled) return;

        jdbcTemplate.update("DELETE FROM expense_category_limits");
        log.info("Mevcut harcama kategori limitleri silindi.");

        for (String role : ROLES) {
            for (Object[] cat : CATEGORIES) {
                jdbcTemplate.update(
                    "INSERT INTO expense_category_limits (role, category, max_amount, is_allowed) VALUES (?, ?, ?, ?)",
                    role, cat[0], cat[1], true
                );
            }
        }
        log.info("Harcama kategori limitleri doğru Türkçe adlarla yeniden oluşturuldu ({} rol × {} kategori).",
                 ROLES.length, CATEGORIES.length);
    }
}
