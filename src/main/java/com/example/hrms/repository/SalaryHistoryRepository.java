package com.example.hrms.repository;

import com.example.hrms.entity.SalaryHistory;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface SalaryHistoryRepository extends GenericRepository<SalaryHistory> {

    List<SalaryHistory> findByEmployeeIdOrderByEffectiveDateDesc(Long employeeId);

    @Query("""
        SELECT sh FROM SalaryHistory sh
        JOIN FETCH sh.employee e
        ORDER BY sh.effectiveDate DESC
        LIMIT 20
        """)
    List<SalaryHistory> findTop20WithEmployee();

    @Query("""
        SELECT sh FROM SalaryHistory sh
        JOIN FETCH sh.employee e
        WHERE e.id = :empId
        ORDER BY sh.effectiveDate DESC
        LIMIT 20
        """)
    List<SalaryHistory> findTop20ByEmployeeIdWithEmployee(Long empId);

    Optional<SalaryHistory> findTopByEmployee_IdOrderByEffectiveDateDesc(Long empId);
}
