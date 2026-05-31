package com.example.hrms.service;

import com.example.hrms.common.dto.ServiceResponse;
import com.example.hrms.dto.ExpenseDto;
import com.example.hrms.entity.Expense;
import com.example.hrms.entity.ExpenseCategoryLimit;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.Optional;

public interface IExpenseService {

    Expense submit(Expense expense);

    void approve(Long expenseId, Long approverId, String notes);

    void reject(Long expenseId, Long approverId, String notes);

    void markReimbursed(Long expenseId);

    List<Expense> getByEmployee(Long employeeId);

    List<Expense> getPending();

    List<Expense> getByStatus(String status);

    Optional<Expense> findById(Long id);

    ServiceResponse<ExpenseDto> findPage(String status, String category, String keyword, Pageable pageable);

    ServiceResponse<ExpenseDto> submitExpense(ExpenseDto dto, Long employeeId);

    ServiceResponse<ExpenseDto> createExpense(ExpenseDto dto, String role, Long empId);

    ServiceResponse<ExpenseDto> approveExpense(Long expenseId, String action, String notes,
                                               String role, Long approverId);

    List<Expense> getExpenseList(String role, Long empId);

    Long getHrDeptId();

    List<ExpenseCategoryLimit> getAllowedCategories(String role);
}
