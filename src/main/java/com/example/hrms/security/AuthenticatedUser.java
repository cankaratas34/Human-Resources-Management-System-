package com.example.hrms.security;

import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.User;

import java.util.Collection;

public class AuthenticatedUser extends User {

    private final String displayName;
    private final Long employeeId;
    private final String systemRole;
    private final Long managerId;

    public AuthenticatedUser(String username, String password,
                             Collection<? extends GrantedAuthority> authorities,
                             String displayName, Long employeeId,
                             String systemRole, Long managerId) {
        super(username, password, authorities);
        this.displayName = displayName;
        this.employeeId = employeeId;
        this.systemRole = systemRole;
        this.managerId = managerId;
    }

    public String getDisplayName() { return displayName; }
    public Long getEmployeeId() { return employeeId; }
    public String getSystemRole() { return systemRole; }
    public Long getManagerId() { return managerId; }
}
