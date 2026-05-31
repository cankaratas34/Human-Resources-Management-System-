package com.example.hrms.service;

import com.example.hrms.common.dto.ServiceResponse;
import com.example.hrms.dto.LeaveRequestDto;
import com.example.hrms.entity.*;
import com.example.hrms.repository.*;
import com.example.hrms.service.impl.LeaveBalanceEnsurer;
import com.example.hrms.service.impl.LeaveServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class LeaveServiceImplTest {

    @Mock LeaveRequestRepository    leaveRequestRepository;
    @Mock LeaveBalanceRepository    leaveBalanceRepository;
    @Mock LeaveApprovalWorkflowRepository leaveApprovalWorkflowRepository;
    @Mock ManagerNotificationRepository   managerNotificationRepository;
    @Mock EmployeeRepository        employeeRepository;
    @Mock ShiftAssignmentRepository shiftAssignmentRepository;
    @Mock LeaveBalanceEnsurer       leaveBalanceEnsurer;

    @InjectMocks LeaveServiceImpl leaveService;

    private Employee  employee;
    private LocalDate futureMonday;
    private LocalDate futureWednesday;

    @BeforeEach
    void setUp() {
        futureMonday    = LocalDate.now().with(TemporalAdjusters.next(DayOfWeek.MONDAY)).plusWeeks(1);
        futureWednesday = futureMonday.plusDays(2);

        UserCredential user = UserCredential.builder()
                .username("test@company.com")
                .passwordHash("$2a$10$hash")
                .role("EMPLOYEE")
                .build();

        employee = Employee.builder()
                .firstName("Ali")
                .lastName("Yılmaz")
                .email("ali@company.com")
                .phone("5551234567")
                .identityNumber("12345678901")
                .hireDate(LocalDate.now().minusYears(2))
                .active(true)
                .user(user)
                .build();
        employee.setId(1L);
    }

@Test
    @DisplayName("Geçerli bir hastalık izni talebi PENDING statüsüyle kaydedilmeli")
    void shouldCreateLeaveRequestSuccessfullyAndSaveWithPendingStatus() {
        LeaveRequestDto dto = LeaveRequestDto.builder()
                .leaveType("Hastalık")
                .startDate(futureMonday)
                .endDate(futureWednesday)
                .reason("Grip")
                .build();

        when(employeeRepository.findById(1L)).thenReturn(Optional.of(employee));
        when(leaveRequestRepository.countOverlap(1L, futureMonday, futureWednesday)).thenReturn(0L);
        when(leaveRequestRepository.existsByEmployee_IdAndLeaveTypeAndStatus(1L, "Hastalık", "PENDING"))
                .thenReturn(false);
        doNothing().when(leaveBalanceEnsurer)
                .ensureTurkishBalance(any(), eq("Hastalık"), eq("SICK_LEAVE"), anyShort());

        LeaveBalance balance = LeaveBalance.builder()
                .leaveType("Hastalık")
                .totalEntitlement(BigDecimal.valueOf(10))
                .usedDays(BigDecimal.ZERO)
                .build();
        when(leaveBalanceRepository.findByEmployeeIdAndLeaveTypeAndYear(eq(1L), eq("Hastalık"), anyShort()))
                .thenReturn(Optional.of(balance));
        when(leaveRequestRepository.save(any(LeaveRequest.class))).thenAnswer(inv -> inv.getArgument(0));

        ServiceResponse<LeaveRequestDto> response = leaveService.createLeaveRequest(dto, "EMPLOYEE", 1L);

        assertTrue(response.isSuccessful(), "Yanıt başarılı olmalı");
        assertEquals("İzin talebi oluşturuldu.", response.getMessage());
        verify(leaveRequestRepository).save(argThat(req -> "PENDING".equals(req.getStatus())));
    }

    @Test
    @DisplayName("Yıllık izin talebi 2 yıllık kıdemi olan çalışan için başarıyla oluşturulmalı")
    void shouldCreateAnnualLeaveSuccessfullyWhenEmployeeHasEnoughSeniority() {
        LeaveRequestDto dto = LeaveRequestDto.builder()
                .leaveType("Yıllık")
                .startDate(futureMonday)
                .endDate(futureWednesday)
                .build();

        when(employeeRepository.findById(1L)).thenReturn(Optional.of(employee));
        when(leaveRequestRepository.countOverlap(1L, futureMonday, futureWednesday)).thenReturn(0L);
        when(leaveRequestRepository.existsByEmployee_IdAndLeaveTypeAndStatus(1L, "Yıllık", "PENDING"))
                .thenReturn(false);
        doNothing().when(leaveBalanceEnsurer)
                .ensureTurkishBalance(any(), eq("Yıllık"), eq("ANNUAL_LEAVE"), anyShort());

        LeaveBalance balance = LeaveBalance.builder()
                .leaveType("Yıllık")
                .totalEntitlement(BigDecimal.valueOf(14))
                .usedDays(BigDecimal.ZERO)
                .build();
        when(leaveBalanceRepository.findByEmployeeIdAndLeaveTypeAndYear(eq(1L), eq("Yıllık"), anyShort()))
                .thenReturn(Optional.of(balance));
        when(leaveRequestRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        ServiceResponse<LeaveRequestDto> response = leaveService.createLeaveRequest(dto, "EMPLOYEE", 1L);

        assertTrue(response.isSuccessful());
        verify(leaveRequestRepository).save(any(LeaveRequest.class));
    }

@Test
    @DisplayName("HR Direktörü izin talebi oluşturamaz")
    void shouldReturnFailureWhenHrAdminTriesToCreateLeaveRequest() {
        LeaveRequestDto dto = LeaveRequestDto.builder()
                .leaveType("Yıllık")
                .startDate(futureMonday)
                .endDate(futureWednesday)
                .build();

        ServiceResponse<LeaveRequestDto> response = leaveService.createLeaveRequest(dto, "HR_ADMIN", 1L);

        assertFalse(response.isSuccessful());
        assertTrue(response.getMessage().contains("HR Direktörü"));
        verifyNoInteractions(leaveRequestRepository, employeeRepository);
    }

    @Test
    @DisplayName("Geçmiş bir başlangıç tarihi ile izin talebi başarısız olmalı")
    void shouldReturnFailureWhenStartDateIsInThePast() {
        LeaveRequestDto dto = LeaveRequestDto.builder()
                .leaveType("Hastalık")
                .startDate(LocalDate.now().minusDays(3))
                .endDate(LocalDate.now().plusDays(1))
                .build();

        ServiceResponse<LeaveRequestDto> response = leaveService.createLeaveRequest(dto, "EMPLOYEE", 1L);

        assertFalse(response.isSuccessful());
        assertTrue(response.getMessage().contains("geçmiş"));
    }

    @Test
    @DisplayName("Bitiş tarihi başlangıç tarihinden önce ise talep reddedilmeli")
    void shouldReturnFailureWhenEndDateIsBeforeStartDate() {
        LeaveRequestDto dto = LeaveRequestDto.builder()
                .leaveType("Hastalık")
                .startDate(futureWednesday)
                .endDate(futureMonday)
                .build();

        ServiceResponse<LeaveRequestDto> response = leaveService.createLeaveRequest(dto, "EMPLOYEE", 1L);

        assertFalse(response.isSuccessful());
        assertTrue(response.getMessage().contains("Bitiş tarihi"));
    }

    @Test
    @DisplayName("Stajyer, hastalık/mazeret dışında izin türü talep edemez")
    void shouldReturnFailureWhenInternRequestsAnnualLeave() {
        LeaveRequestDto dto = LeaveRequestDto.builder()
                .leaveType("Yıllık")
                .startDate(futureMonday)
                .endDate(futureWednesday)
                .build();

        ServiceResponse<LeaveRequestDto> response = leaveService.createLeaveRequest(dto, "INTERN", 1L);

        assertFalse(response.isSuccessful());
        assertTrue(response.getMessage().contains("Stajyer"));
    }

    @Test
    @DisplayName("365 günden az kıdemi olan çalışan yıllık izin kullanamaz")
    void shouldReturnFailureWhenAnnualLeaveRequestedWithoutRequiredSeniority() {
        UserCredential user = UserCredential.builder()
                .username("yeni@company.com").passwordHash("hash").role("EMPLOYEE").build();
        Employee newEmployee = Employee.builder()
                .firstName("Yeni").lastName("Çalışan")
                .email("yeni@company.com").phone("5559876543").identityNumber("98765432101")
                .hireDate(LocalDate.now().minusDays(100))
                .active(true).user(user).build();
        newEmployee.setId(2L);

        LeaveRequestDto dto = LeaveRequestDto.builder()
                .leaveType("Yıllık")
                .startDate(futureMonday)
                .endDate(futureWednesday)
                .build();

        when(employeeRepository.findById(2L)).thenReturn(Optional.of(newEmployee));

        ServiceResponse<LeaveRequestDto> response = leaveService.createLeaveRequest(dto, "EMPLOYEE", 2L);

        assertFalse(response.isSuccessful());
        assertTrue(response.getMessage().contains("365 gün"));
    }

    @Test
    @DisplayName("Mevcut izinle çakışan tarih aralığında talep reddedilmeli")
    void shouldReturnFailureWhenLeaveRequestOverlapsWithExistingApprovedLeave() {
        LeaveRequestDto dto = LeaveRequestDto.builder()
                .leaveType("Hastalık")
                .startDate(futureMonday)
                .endDate(futureWednesday)
                .build();

        when(employeeRepository.findById(1L)).thenReturn(Optional.of(employee));
        when(leaveRequestRepository.countOverlap(1L, futureMonday, futureWednesday)).thenReturn(1L);

        ServiceResponse<LeaveRequestDto> response = leaveService.createLeaveRequest(dto, "EMPLOYEE", 1L);

        assertFalse(response.isSuccessful());
        assertTrue(response.getMessage().contains("zaten") || response.getMessage().contains("aralığı"));
    }

    @Test
    @DisplayName("Aynı türde bekleyen talep varken yeni talep oluşturulamaz")
    void shouldReturnFailureWhenDuplicatePendingLeaveOfSameTypeExists() {
        LeaveRequestDto dto = LeaveRequestDto.builder()
                .leaveType("Hastalık")
                .startDate(futureMonday)
                .endDate(futureWednesday)
                .build();

        when(employeeRepository.findById(1L)).thenReturn(Optional.of(employee));
        when(leaveRequestRepository.countOverlap(1L, futureMonday, futureWednesday)).thenReturn(0L);
        when(leaveRequestRepository.existsByEmployee_IdAndLeaveTypeAndStatus(1L, "Hastalık", "PENDING"))
                .thenReturn(true);

        ServiceResponse<LeaveRequestDto> response = leaveService.createLeaveRequest(dto, "EMPLOYEE", 1L);

        assertFalse(response.isSuccessful());
        assertTrue(response.getMessage().contains("bekleyen") || response.getMessage().contains("mevcut"));
    }

    @Test
    @DisplayName("Yetersiz izin bakiyesi olduğunda talep reddedilmeli")
    void shouldReturnFailureWhenLeaveBalanceIsInsufficientForRequestedDays() {
        LeaveRequestDto dto = LeaveRequestDto.builder()
                .leaveType("Hastalık")
                .startDate(futureMonday)
                .endDate(futureMonday.plusDays(9))
                .build();

        when(employeeRepository.findById(1L)).thenReturn(Optional.of(employee));
        when(leaveRequestRepository.countOverlap(anyLong(), any(), any())).thenReturn(0L);
        when(leaveRequestRepository.existsByEmployee_IdAndLeaveTypeAndStatus(anyLong(), any(), any()))
                .thenReturn(false);
        doNothing().when(leaveBalanceEnsurer).ensureTurkishBalance(any(), any(), any(), anyShort());

        LeaveBalance balance = LeaveBalance.builder()
                .leaveType("Hastalık")
                .totalEntitlement(BigDecimal.valueOf(3))
                .usedDays(BigDecimal.ZERO)
                .build();
        when(leaveBalanceRepository.findByEmployeeIdAndLeaveTypeAndYear(eq(1L), eq("Hastalık"), anyShort()))
                .thenReturn(Optional.of(balance));

        ServiceResponse<LeaveRequestDto> response = leaveService.createLeaveRequest(dto, "EMPLOYEE", 1L);

        assertFalse(response.isSuccessful());
        assertTrue(response.getMessage().contains("Yetersiz") || response.getMessage().contains("bakiye"));
    }

    @Test
    @DisplayName("EMPLOYEE rolü başka çalışanın iznini onaylayamaz")
    void shouldReturnFailureWhenEmployeeTriesToApproveLeaveRequest() {
        ServiceResponse<LeaveRequestDto> response =
                leaveService.approveLeaveRequest(99L, "APPROVED", null, "EMPLOYEE", 1L);

        assertFalse(response.isSuccessful());
        assertTrue(response.getMessage().contains("yetki"));
        verifyNoInteractions(leaveRequestRepository);
    }
}
