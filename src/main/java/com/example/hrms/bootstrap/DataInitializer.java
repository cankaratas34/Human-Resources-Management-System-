package com.example.hrms.bootstrap;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;

@Slf4j
@Configuration(proxyBeanMethods = false)
@RequiredArgsConstructor
public class DataInitializer {

    private final JdbcTemplate jdbcTemplate;
    private final PasswordEncoder passwordEncoder;

    @Bean
    CommandLineRunner seedHrData() {
        return args -> {
            String hash = passwordEncoder.encode("pass123");
            int updated = jdbcTemplate.update(
                "UPDATE users SET password_hash = ?, is_active = 1 WHERE username = 'sys.admin'",
                hash
            );
            if (updated > 0) {
                log.info("sys.admin sifresi guncellendi. Hash: {}", hash);
            } else {
                jdbcTemplate.update(
                    "INSERT INTO users (username, password_hash, role, is_active) VALUES ('sys.admin', ?, 'HR_ADMIN', 1)",
                    hash
                );
                log.info("sys.admin olusturuldu. Hash: {}", hash);
            }
        };
    }
}
