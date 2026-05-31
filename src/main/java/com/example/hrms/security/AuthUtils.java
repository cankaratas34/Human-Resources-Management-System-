package com.example.hrms.security;

import com.example.hrms.common.dto.UserSummaryDto;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.Optional;

public final class AuthUtils {

    private AuthUtils() {
    }

    public static Optional<UserSummaryDto> currentUser() {
        return currentPrincipal().map(user -> UserSummaryDto.builder()
                .username(user.getUsername())
                .fullName(user.getDisplayName())
                .employeeId(user.getEmployeeId())
                .systemRole(user.getSystemRole())
                .build());
    }

    public static Optional<AuthenticatedUser> currentPrincipal() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated()) return Optional.empty();
        Object principal = auth.getPrincipal();
        if (!(principal instanceof AuthenticatedUser)) return Optional.empty();
        return Optional.of((AuthenticatedUser) principal);
    }

    public static boolean isHrDirector(AuthenticatedUser user) {
        return user != null && "HR_ADMIN".equals(user.getSystemRole());
    }

    public static boolean isHrManager(AuthenticatedUser user) {
        return user != null && "HR_MANAGER".equals(user.getSystemRole());
    }

    public static boolean isHrPrivileged(AuthenticatedUser user) {
        if (user == null) return false;
        String role = user.getSystemRole();
        return "HR_ADMIN".equals(role) || "HR_MANAGER".equals(role);
    }
}
