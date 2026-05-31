package com.example.hrms.controller;

import com.example.hrms.entity.Department;
import com.example.hrms.entity.Employee;
import com.example.hrms.exception.BusinessException;
import com.example.hrms.repository.DepartmentRepository;
import com.example.hrms.repository.EmployeeRepository;
import com.example.hrms.security.AppUserDetailsService;
import com.example.hrms.security.AuthenticatedUser;
import com.example.hrms.security.SecurityConfig;
import com.example.hrms.service.IProjectService;
import com.example.hrms.service.IProjectTodoService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(controllers = com.example.hrms.controller.web.ProjectWebController.class)
@AutoConfigureMockMvc
@Import(SecurityConfig.class)
class ProjectWebControllerTest {

    @Autowired
    MockMvc mockMvc;

    @MockitoBean IProjectService         projectService;
    @MockitoBean IProjectTodoService     todoService;
    @MockitoBean EmployeeRepository      employeeRepository;
    @MockitoBean DepartmentRepository    departmentRepository;
    @MockitoBean AppUserDetailsService   appUserDetailsService;

private Authentication buildAuth(String role, Long empId) {
        AuthenticatedUser principal = new AuthenticatedUser(
                "test@company.com", "password123",
                List.of(new SimpleGrantedAuthority("ROLE_" + role)),
                "Test Kullanıcı", empId, role, null
        );
        return new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities());
    }

@Test
    @DisplayName("GET /projects HR_ADMIN rolü için HTTP 200 döndürmeli")
    void shouldReturn200OkWhenHrAdminAccessesProjectList() throws Exception {
        when(projectService.getProjectsForRole(eq("HR_ADMIN"), eq(1L), isNull()))
                .thenReturn(List.of());

        mockMvc.perform(get("/projects")
                        .with(authentication(buildAuth("HR_ADMIN", 1L))))
                .andExpect(status().isOk())
                .andExpect(view().name("projects/list"))
                .andExpect(model().attributeExists("projects", "canCreate"));
    }

    @Test
    @DisplayName("GET /projects EMPLOYEE rolü için /projects'e HTTP 200 döndürmeli")
    void shouldReturn200OkWhenEmployeeAccessesProjectList() throws Exception {
        Department dept = Department.builder().name("IT").build();
        dept.setId(3L);

        Employee emp = Employee.builder()
                .firstName("Test").lastName("User")
                .email("t@c.com").phone("5551111").identityNumber("12312312312")
                .hireDate(LocalDate.now().minusYears(1))
                .active(true).department(dept)
                .user(com.example.hrms.entity.UserCredential.builder()
                        .username("t@c.com").passwordHash("h").role("EMPLOYEE").build())
                .build();
        emp.setId(2L);

        when(employeeRepository.findById(2L)).thenReturn(Optional.of(emp));
        when(projectService.getProjectsForRole(eq("EMPLOYEE"), eq(2L), eq(3L)))
                .thenReturn(List.of());

        mockMvc.perform(get("/projects")
                        .with(authentication(buildAuth("EMPLOYEE", 2L))))
                .andExpect(status().isOk())
                .andExpect(view().name("projects/list"));
    }

@Test
    @DisplayName("POST /projects/{id}/status HR_ADMIN olmayan rol için işlem yapılmadan /projects/{id}'ye redirect yapmalı")
    void shouldRedirectWithoutChangingStatusWhenRoleIsNotHrAdmin() throws Exception {
        mockMvc.perform(post("/projects/1/status")
                        .with(authentication(buildAuth("MANAGER", 5L)))
                        .with(csrf())
                        .param("status", "active"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/projects/1"));

        verify(projectService, never()).changeProjectStatus(anyLong(), anyString(), any());
    }

    @Test
    @DisplayName("POST /projects/{id}/status BusinessException fırlatılırsa HR_ADMIN için /projects/{id}'ye redirect yapmalı")
    void shouldRedirectToProjectPageWhenStatusChangeThrowsBusinessException() throws Exception {
        doThrow(new BusinessException("İptal edilmiş bir projenin durumu değiştirilemez."))
                .when(projectService).changeProjectStatus(eq(1L), eq("active"), isNull());

        mockMvc.perform(post("/projects/1/status")
                        .with(authentication(buildAuth("HR_ADMIN", 1L)))
                        .with(csrf())
                        .param("status", "active"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/projects/1"));
    }

@Test
    @DisplayName("POST /projects/{id}/members/add başarılı üye eklemesi sonrası /projects/{id}'ye redirect yapmalı")
    void shouldRedirectToProjectPageAfterSuccessfulMemberAddition() throws Exception {
        doNothing().when(projectService)
                .addMemberWithAuth(eq(1L), eq(10L), eq("HR_ADMIN"), eq(1L));

        mockMvc.perform(post("/projects/1/members/add")
                        .with(authentication(buildAuth("HR_ADMIN", 1L)))
                        .with(csrf())
                        .param("employeeId", "10"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/projects/1"));
    }

    @Test
    @DisplayName("POST /projects/{id}/members/add BusinessException fırlatılırsa yine /projects/{id}'ye redirect yapmalı")
    void shouldRedirectToProjectPageWhenMemberAdditionThrowsBusinessException() throws Exception {
        doThrow(new BusinessException("HR Admin kendisini bir projeye ekleyemez."))
                .when(projectService).addMemberWithAuth(eq(1L), eq(1L), eq("HR_ADMIN"), eq(1L));

        mockMvc.perform(post("/projects/1/members/add")
                        .with(authentication(buildAuth("HR_ADMIN", 1L)))
                        .with(csrf())
                        .param("employeeId", "1"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/projects/1"));
    }
}
