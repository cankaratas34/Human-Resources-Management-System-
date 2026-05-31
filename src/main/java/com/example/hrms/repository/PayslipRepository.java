package com.example.hrms.repository;

import com.example.hrms.entity.Payslip;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface PayslipRepository extends GenericRepository<Payslip> {

    List<Payslip> findByEmployeeIdOrderByPayPeriodYearDescPayPeriodMonthDesc(Long employeeId);

    boolean existsByEmployeeIdAndPayPeriodYearAndPayPeriodMonth(Long employeeId, short year, byte month);

    @Query("""
        SELECT p FROM Payslip p
        JOIN FETCH p.employee e
        JOIN FETCH e.department
        JOIN FETCH e.role
        ORDER BY p.payPeriodYear DESC, p.payPeriodMonth DESC
        """)
    List<Payslip> findAllFetched();

    @Query("""
        SELECT p FROM Payslip p
        JOIN FETCH p.employee e
        JOIN FETCH e.department
        JOIN FETCH e.role
        WHERE e.id = :empId
        ORDER BY p.payPeriodYear DESC, p.payPeriodMonth DESC
        """)
    List<Payslip> findByEmployeeIdFetched(@Param("empId") Long empId);

    Optional<Payslip> findTopByEmployee_IdOrderByPayPeriodYearDescPayPeriodMonthDesc(Long empId);
}
