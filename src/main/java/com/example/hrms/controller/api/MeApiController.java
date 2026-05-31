package com.example.hrms.controller.api;

import com.example.hrms.security.AuthUtils;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
public class MeApiController {

    @GetMapping("/api/me")
    public ResponseEntity<?> me() {
        return AuthUtils.currentPrincipal()
                .<ResponseEntity<?>>map(u -> ResponseEntity.ok(Map.of(
                        "username",   u.getUsername(),
                        "fullName",   u.getDisplayName() != null ? u.getDisplayName() : u.getUsername(),
                        "systemRole", u.getSystemRole()  != null ? u.getSystemRole()  : "",
                        "employeeId", u.getEmployeeId()  != null ? u.getEmployeeId()  : -1L
                )))
                .orElseGet(() -> ResponseEntity.status(HttpStatus.UNAUTHORIZED).build());
    }
}
