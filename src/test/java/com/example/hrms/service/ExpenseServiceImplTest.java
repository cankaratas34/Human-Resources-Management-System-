package com.example.hrms.service;

import com.example.hrms.common.dto.ServiceResponse;
import com.example.hrms.dto.ExpenseDto;
import com.example.hrms.entity.*;
import com.example.hrms.repository.*;
import com.example.hrms.service.impl.ExpenseServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ExpenseServiceImplTest {

    @Mock ExpenseRepository              expenseRepository;
    @Mock EmployeeRepository             employeeRepository;
    @Mock ExpenseCategoryLimitRepository categoryLimitRepository;
    @Mock ManagerNotificationRepository  notificationRepository;
    @Mock LeaveRequestRepository         leaveRequestRepository;

    @InjectMocks ExpenseServiceImpl expenseService;

    private Employee          employee;
    private ExpenseCategoryLimit ulaşımLimit;

    @BeforeEach
    void setUp() {
        UserCredential cred = UserCredential.builder()
                .username("emp@company.com").passwordHash("hash").role("EMPLOYEE").build();

        Department dept = Department.builder().name("Operasyon").build();
        dept.setId(3L);

        employee = Employee.builder()
                .firstName("Selin").lastName("Demir")
                .email("selin@company.com").phone("5559998877")
                .identityNumber("55555555555")
                .hireDate(LocalDate.now().minusYears(1))
                .active(true).user(cred).department(dept).build();
        employee.setId(1L);

        ulaşımLimit = ExpenseCategoryLimit.builder()
                .role("EMPLOYEE")
                .category("Ulaşım")
                .maxAmount(new BigDecimal("7500.00"))
                .allowed(true)
                .build();
    }

@Test
    @DisplayName("Limit dahilinde geçerli harcama talebi başarıyla PENDING olarak kaydedilmeli")
    void shouldCreateExpenseSuccessfullyWhenAmountIsWithinCategoryLimit() {
        ExpenseDto dto = ExpenseDto.builder()
                .category("Ulaşım")
                .amount(new BigDecimal("500.00"))
                .description("Ankara–İstanbul uçak bileti")
                .build();

        when(leaveRequestRepository.countApprovedLeaveOnDate(eq(1L), any(LocalDate.class))).thenReturn(0L);
        when(expenseRepository.countSameDayCategory(eq(1L), eq("Ulaşım"), any(), any())).thenReturn(0L);
        when(categoryLimitRepository.findByRoleAndCategory("EMPLOYEE", "Ulaşım"))
                .thenReturn(Optional.of(ulaşımLimit));
        when(employeeRepository.findById(1L)).thenReturn(Optional.of(employee));
        when(expenseRepository.save(any(Expense.class))).thenAnswer(inv -> inv.getArgument(0));

        ServiceResponse<ExpenseDto> response = expenseService.createExpense(dto, "EMPLOYEE", 1L);

        assertTrue(response.isSuccessful());
        verify(expenseRepository).save(argThat(e ->
                "PENDING".equals(e.getStatus()) && "Ulaşım".equals(e.getCategory())));
    }

@Test
    @DisplayName("HR Direktörü harcama talebi oluşturamaz")
    void shouldReturnFailureWhenHrAdminTriesToCreateExpense() {
        ExpenseDto dto = ExpenseDto.builder()
                .category("Ulaşım").amount(new BigDecimal("100.00")).description("test").build();

        ServiceResponse<ExpenseDto> response = expenseService.createExpense(dto, "HR_ADMIN", 1L);

        assertFalse(response.isSuccessful());
        assertTrue(response.getMessage().contains("Rolünüz"));
        verifyNoInteractions(expenseRepository, categoryLimitRepository);
    }

    @Test
    @DisplayName("Stajyer harcama talebi oluşturamaz")
    void shouldReturnFailureWhenInternTriesToCreateExpense() {
        ExpenseDto dto = ExpenseDto.builder()
                .category("Ulaşım").amount(new BigDecimal("100.00")).description("test").build();

        ServiceResponse<ExpenseDto> response = expenseService.createExpense(dto, "INTERN", 1L);

        assertFalse(response.isSuccessful());
        assertTrue(response.getMessage().contains("Rolünüz"));
    }

@Test
    @DisplayName("Sıfır tutar ile harcama talebi başarısız olmalı")
    void shouldReturnFailureWhenExpenseAmountIsZero() {
        ExpenseDto dto = ExpenseDto.builder()
                .category("Ulaşım").amount(BigDecimal.ZERO).description("test").build();

        ServiceResponse<ExpenseDto> response = expenseService.createExpense(dto, "EMPLOYEE", 1L);

        assertFalse(response.isSuccessful());
        assertTrue(response.getMessage().contains("sıfır") || response.getMessage().contains("büyük"));
    }

    @Test
    @DisplayName("Negatif tutar ile harcama talebi başarısız olmalı")
    void shouldReturnFailureWhenExpenseAmountIsNegative() {
        ExpenseDto dto = ExpenseDto.builder()
                .category("Yemek").amount(new BigDecimal("-50.00")).description("test").build();

        ServiceResponse<ExpenseDto> response = expenseService.createExpense(dto, "EMPLOYEE", 1L);

        assertFalse(response.isSuccessful());
    }

@Test
    @DisplayName("Kategori limiti aşıldığında harcama talebi reddedilmeli")
    void shouldReturnFailureWhenExpenseAmountExceedsCategoryLimit() {
        ExpenseDto dto = ExpenseDto.builder()
                .category("Ulaşım")
                .amount(new BigDecimal("9000.00"))
                .description("Pahalı bilet")
                .build();

        when(leaveRequestRepository.countApprovedLeaveOnDate(eq(1L), any())).thenReturn(0L);
        when(expenseRepository.countSameDayCategory(eq(1L), eq("Ulaşım"), any(), any())).thenReturn(0L);
        when(categoryLimitRepository.findByRoleAndCategory("EMPLOYEE", "Ulaşım"))
                .thenReturn(Optional.of(ulaşımLimit));

        ServiceResponse<ExpenseDto> response = expenseService.createExpense(dto, "EMPLOYEE", 1L);

        assertFalse(response.isSuccessful());
        assertTrue(response.getMessage().contains("7500") || response.getMessage().contains("limit")
                || response.getMessage().contains("aşmaktadır"));
    }

    @Test
    @DisplayName("Tanımlı kategori limiti olmadan harcama talebi reddedilmeli")
    void shouldReturnFailureWhenCategoryLimitIsNotDefinedForRole() {
        ExpenseDto dto = ExpenseDto.builder()
                .category("Konferans")
                .amount(new BigDecimal("1000.00"))
                .description("Konferans katılımı")
                .build();

        when(leaveRequestRepository.countApprovedLeaveOnDate(eq(1L), any())).thenReturn(0L);
        when(expenseRepository.countSameDayCategory(eq(1L), eq("Konferans"), any(), any())).thenReturn(0L);
        when(categoryLimitRepository.findByRoleAndCategory("EMPLOYEE", "Konferans"))
                .thenReturn(Optional.empty());

        ServiceResponse<ExpenseDto> response = expenseService.createExpense(dto, "EMPLOYEE", 1L);

        assertFalse(response.isSuccessful());
        assertTrue(response.getMessage().contains("politika") || response.getMessage().contains("bulunamadı"));
    }

    @Test
    @DisplayName("Aynı gün aynı kategoride harcama varsa yeni talep reddedilmeli")
    void shouldReturnFailureWhenSameDayAndSameCategoryExpenseAlreadyExists() {
        ExpenseDto dto = ExpenseDto.builder()
                .category("Yemek")
                .amount(new BigDecimal("100.00"))
                .description("İkinci öğle yemeği")
                .build();

        when(leaveRequestRepository.countApprovedLeaveOnDate(eq(1L), any())).thenReturn(0L);
        when(expenseRepository.countSameDayCategory(eq(1L), eq("Yemek"), any(), any())).thenReturn(1L);

        ServiceResponse<ExpenseDto> response = expenseService.createExpense(dto, "EMPLOYEE", 1L);

        assertFalse(response.isSuccessful());
        assertTrue(response.getMessage().contains("bugün") || response.getMessage().contains("zaten"));
    }
}
