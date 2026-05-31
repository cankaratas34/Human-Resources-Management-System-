package com.example.hrms.repository;

import com.example.hrms.entity.Expense;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface ExpenseRepository extends GenericRepository<Expense> {

    List<Expense> findByEmployeeId(Long employeeId);

    List<Expense> findByEmployeeIdOrderByCreatedAtDesc(Long employeeId);

    List<Expense> findByStatus(String status);

    List<Expense> findByCategory(String category);

    List<Expense> findByEmployeeIdAndStatus(Long employeeId, String status);

    @Query(value = """
        SELECT COALESCE(SUM(amount), 0)
        FROM expenses
        WHERE employee_id = :empId
          AND status = 'APPROVED'
          AND MONTH(expense_date) = :month
          AND YEAR(expense_date) = :year
        """, nativeQuery = true)
    java.math.BigDecimal sumApprovedExpensesInMonth(@Param("empId") Long empId,
                                                     @Param("month") int month,
                                                     @Param("year") int year);

    List<Expense> findByEmployee_Department_IdAndEmployee_IdNot(Long departmentId, Long employeeId);

    @Query("""
        SELECT COUNT(ex) FROM Expense ex
        WHERE ex.employee.id = :empId
          AND ex.category = :category
          AND ex.status <> 'REJECTED'
          AND ex.expenseDate >= :startOfDay
          AND ex.expenseDate < :endOfDay
        """)
    long countSameDayCategory(@Param("empId") Long empId,
                               @Param("category") String category,
                               @Param("startOfDay") LocalDateTime startOfDay,
                               @Param("endOfDay") LocalDateTime endOfDay);

    @Query("""
        SELECT ex FROM Expense ex
        WHERE ex.employee.id = :empId
           OR (ex.employee.manager.id = :managerId AND ex.employee.department.id = :deptId)
        ORDER BY ex.createdAt DESC
        """)
    List<Expense> findByEmployeeIdOrManagerId(@Param("empId") Long empId,
                                               @Param("managerId") Long managerId,
                                               @Param("deptId") Long deptId);

    @Query("""
        SELECT DISTINCT ex FROM Expense ex
        WHERE ex.employee.id = :empId
           OR ex.employee.user.role = 'MANAGER'
           OR (ex.employee.user.role IN ('EMPLOYEE', 'INTERN')
               AND ex.employee.department.id = :hrDeptId)
        ORDER BY ex.createdAt DESC
        """)
    List<Expense> findForHrManager(@Param("empId") Long empId,
                                    @Param("hrDeptId") Long hrDeptId);
}
