package com.example.hrms.repository;

import com.example.hrms.entity.ShiftAssignment;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface ShiftAssignmentRepository extends GenericRepository<ShiftAssignment> {

    @Query("SELECT sa FROM ShiftAssignment sa JOIN FETCH sa.shift WHERE sa.employee.id = :employeeId")
    List<ShiftAssignment> findByEmployeeId(@Param("employeeId") Long employeeId);

    Optional<ShiftAssignment> findByEmployee_IdAndShiftDate(Long employeeId, LocalDate shiftDate);

    List<ShiftAssignment> findByShiftId(Long shiftId);

    boolean existsByEmployee_IdAndShiftDate(Long employeeId, LocalDate shiftDate);

    boolean existsByEmployee_IdAndShiftDateBetween(Long employeeId, LocalDate startDate, LocalDate endDate);

    @Query("""
        SELECT sa FROM ShiftAssignment sa
        JOIN FETCH sa.employee e
        JOIN FETCH e.department
        JOIN FETCH sa.shift
        WHERE sa.shiftDate >= :today
        ORDER BY sa.shiftDate ASC, e.lastName ASC
        """)
    List<ShiftAssignment> findAllUpcoming(@Param("today") LocalDate today);

    @Query("""
        SELECT sa FROM ShiftAssignment sa
        JOIN FETCH sa.employee e
        JOIN FETCH e.department
        JOIN FETCH sa.shift
        WHERE e.department.id = :deptId AND sa.shiftDate >= :today
        ORDER BY sa.shiftDate ASC, e.lastName ASC
        """)
    List<ShiftAssignment> findByDepartmentUpcoming(@Param("deptId") Long deptId,
                                                    @Param("today") LocalDate today);

    @Query("""
        SELECT sa FROM ShiftAssignment sa
        JOIN FETCH sa.shift
        WHERE sa.employee.id = :empId AND sa.shiftDate >= :today
        ORDER BY sa.shiftDate ASC
        """)
    List<ShiftAssignment> findByEmployeeUpcoming(@Param("empId") Long empId,
                                                  @Param("today") LocalDate today);

    @Query("""
        SELECT COUNT(sa) FROM ShiftAssignment sa
        WHERE sa.employee.id = :empId
          AND (sa.shiftDate = :saturday OR sa.shiftDate = :sunday)
        """)
    long countWeekendConflict(@Param("empId") Long empId,
                               @Param("saturday") LocalDate saturday,
                               @Param("sunday") LocalDate sunday);

    default List<ShiftAssignment> findByEmployeeIdAndActiveTrue(Long employeeId) {
        return findByEmployeeId(employeeId);
    }
}
