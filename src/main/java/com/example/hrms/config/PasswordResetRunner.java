package com.example.hrms.config;

import com.example.hrms.entity.UserCredential;
import com.example.hrms.repository.UserCredentialRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "app.init.reset-passwords", havingValue = "true")
public class PasswordResetRunner implements CommandLineRunner {

    private final UserCredentialRepository userCredentialRepository;
    private final PasswordEncoder passwordEncoder;
    private final JdbcTemplate jdbcTemplate;

    @Override
    public void run(String... args) {
        try {
            jdbcTemplate.execute(
                "IF NOT EXISTS (" +
                "  SELECT 1 FROM sys.columns " +
                "  WHERE object_id = OBJECT_ID(N'employees') AND name = N'base_salary'" +
                ") ALTER TABLE employees ADD base_salary DECIMAL(12,2) NULL"
            );
            log.info("[Init] employees.base_salary kolonu hazır.");
        } catch (Exception e) {
            log.warn("[Init] base_salary kontrolü başarısız: {}", e.getMessage());
        }

        String hash = passwordEncoder.encode("pass123");
        List<UserCredential> users = userCredentialRepository.findAll();
        users.forEach(u -> u.setPasswordHash(hash));
        userCredentialRepository.saveAll(users);
        log.info("[Init] {} kullanıcının şifresi 'pass123' olarak güncellendi.", users.size());
    }
}
