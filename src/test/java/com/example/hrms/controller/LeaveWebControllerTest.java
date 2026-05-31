package com.example.hrms.controller;

import com.example.hrms.common.dto.ServiceResponse;
import com.example.hrms.dto.LeaveRequestDto;
import com.example.hrms.repository.EmployeeRepository;
import com.example.hrms.security.AppUserDetailsService;
import com.example.hrms.security.AuthenticatedUser;
import com.example.hrms.security.SecurityConfig;
import com.example.hrms.service.ILeaveService;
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

import java.util.List;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(controllers = com.example.hrms.controller.web.LeaveWebController.class)
@AutoConfigureMockMvc
@Import(SecurityConfig.class)
class LeaveWebControllerTest {

    @Autowired
    MockMvc mockMvc;

    @MockitoBean ILeaveService           leaveService;
    @MockitoBean EmployeeRepository      employeeRepository;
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
    @DisplayName("GET /leaves kimlik doğrulamalı EMPLOYEE için HTTP 200 döndürmeli")
    void shouldReturn200OkWhenAuthenticatedEmployeeAccessesLeaveList() throws Exception {
        when(leaveService.getLeaveList("EMPLOYEE", 1L)).thenReturn(List.of());
        when(leaveService.getHrDeptId()).thenReturn(null);
        when(leaveService.getBalanceByEmployee(1L)).thenReturn(List.of());

        mockMvc.perform(get("/leaves")
                        .with(authentication(buildAuth("EMPLOYEE", 1L))))
                .andExpect(status().isOk())
                .andExpect(view().name("leaves/list"));
    }

    @Test
    @DisplayName("GET /leaves kimlik doğrulamasız erişimde login sayfasına yönlendirmeli")
    void shouldRedirectToLoginWhenUnauthenticatedUserAccessesLeaveList() throws Exception {
        mockMvc.perform(get("/leaves"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));
    }

@Test
    @DisplayName("POST /leaves/submit başarılı yanıt sonrası /leaves'e redirect yapmalı")
    void shouldRedirectToLeavesAfterSuccessfulLeaveRequestSubmission() throws Exception {
        when(leaveService.createLeaveRequest(any(LeaveRequestDto.class), eq("EMPLOYEE"), eq(1L)))
                .thenReturn(ServiceResponse.successMessage("İzin talebi oluşturuldu."));

        mockMvc.perform(post("/leaves/submit")
                        .with(authentication(buildAuth("EMPLOYEE", 1L)))
                        .with(csrf())
                        .param("leaveType",  "Hastalık")
                        .param("startDate",  "2026-07-07")
                        .param("endDate",    "2026-07-09")
                        .param("reason",     "Hasta"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/leaves"));
    }

    @Test
    @DisplayName("POST /leaves/submit başarısız yanıt sonrası da /leaves'e redirect yapmalı")
    void shouldRedirectToLeavesEvenAfterFailedLeaveRequestSubmission() throws Exception {
        when(leaveService.createLeaveRequest(any(), anyString(), anyLong()))
                .thenReturn(ServiceResponse.failure("Yetersiz bakiye. Kalan: 2 gün."));

        mockMvc.perform(post("/leaves/submit")
                        .with(authentication(buildAuth("EMPLOYEE", 1L)))
                        .with(csrf())
                        .param("leaveType", "Hastalık")
                        .param("startDate", "2026-07-07")
                        .param("endDate",   "2026-07-19")
                        .param("reason",    "Kronik hastalık"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/leaves"));
    }

@Test
    @DisplayName("POST /leaves/approve/{id} MANAGER rolü için /leaves'e redirect yapmalı")
    void shouldRedirectToLeavesAfterManagerApprovesLeaveRequest() throws Exception {
        when(leaveService.approveLeaveRequest(eq(10L), eq("APPROVED"), isNull(), eq("MANAGER"), eq(5L)))
                .thenReturn(ServiceResponse.successMessage("İzin talebi onaylandı."));

        mockMvc.perform(post("/leaves/approve/10")
                        .with(authentication(buildAuth("MANAGER", 5L)))
                        .with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/leaves"));
    }

@Test
    @DisplayName("POST /leaves/cancel/{id} işlemi sonrası /leaves'e redirect yapmalı")
    void shouldRedirectToLeavesAfterCancellingLeaveRequest() throws Exception {
        mockMvc.perform(post("/leaves/cancel/5")
                        .with(authentication(buildAuth("EMPLOYEE", 1L)))
                        .with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/leaves"));
    }
}
