package com.example.hrms.security;

import com.example.hrms.entity.Employee;
import com.example.hrms.entity.UserCredential;
import com.example.hrms.repository.EmployeeRepository;
import com.example.hrms.repository.UserCredentialRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class AppUserDetailsService implements UserDetailsService {

    private final UserCredentialRepository userCredentialRepository;
    private final EmployeeRepository employeeRepository;

    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        UserCredential user = userCredentialRepository.findByUsernameIgnoreCase(username)
                .orElseThrow(() -> new UsernameNotFoundException("Kullanıcı bulunamadı: " + username));
        if (!user.isActive()) {
            throw new UsernameNotFoundException("Kullanıcı pasif: " + username);
        }

        Employee employee = employeeRepository.findByUser_Id(user.getId()).orElse(null);

        String displayName = employee != null
                ? employee.getFirstName() + " " + employee.getLastName()
                : user.getUsername();
        String systemRole = user.getRole();
        Long employeeId = employee != null ? employee.getId() : null;
        Long managerId = (employee != null && employee.getManager() != null)
                ? employee.getManager().getId() : null;

        return new AuthenticatedUser(user.getUsername(), user.getPasswordHash(),
                List.of(new SimpleGrantedAuthority("ROLE_" + systemRole)),
                displayName, employeeId, systemRole, managerId);
    }
}
