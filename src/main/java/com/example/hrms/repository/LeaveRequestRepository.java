package com.example.hrms.repository;

import com.example.hrms.entity.LeaveRequest;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;

@Repository
public interface LeaveRequestRepository extends GenericRepository<LeaveRequest> {

    List<LeaveRequest> findByStatus(String status);

    List<LeaveRequest> findByEmployeeId(Long employeeId);

    List<LeaveRequest> findByEmployeeIdOrderByCreatedAtDesc(Long employeeId);

    List<LeaveRequest> findByEmployeeIdAndStatus(Long employeeId, String status);

    List<LeaveRequest> findByLeaveType(String leaveType);

    List<LeaveRequest> findByEmployee_Department_IdAndEmployee_IdNot(Long departmentId, Long employeeId);

    @Query(value = """
        SELECT COALESCE(SUM(
            DATEDIFF(DAY,
                CASE WHEN start_date < :firstDay THEN :firstDay ELSE start_date END,
                CASE WHEN end_date > :lastDay   THEN :lastDay  ELSE end_date   END
            ) + 1
        ), 0)
        FROM leave_requests
        WHERE employee_id = :empId
          AND status = 'APPROVED'
          AND leave_type = 'UNPAID_LEAVE'
          AND start_date <= :lastDay
          AND end_date   >= :firstDay
        """, nativeQuery = true)
    int sumUnpaidLeaveDaysInMonth(@Param("empId") Long empId,
                                   @Param("firstDay") LocalDate firstDay,
                                   @Param("lastDay") LocalDate lastDay);

    boolean existsByEmployee_IdAndLeaveTypeAndStatus(Long employeeId, String leaveType, String status);

    @Query("""
        SELECT COUNT(lr) FROM LeaveRequest lr
        WHERE lr.employee.id = :empId
          AND lr.status <> 'REJECTED'
          AND lr.startDate <= :endDate
          AND lr.endDate   >= :startDate
        """)
    long countOverlap(@Param("empId") Long empId,
                      @Param("startDate") LocalDate startDate,
                      @Param("endDate") LocalDate endDate);

    @Query("""
        SELECT COUNT(lr) FROM LeaveRequest lr
        WHERE lr.employee.id = :empId
          AND lr.status = 'APPROVED'
          AND lr.startDate <= :date
          AND lr.endDate   >= :date
        """)
    long countApprovedLeaveOnDate(@Param("empId") Long empId,
                                   @Param("date") LocalDate date);

    @Query("""
        SELECT COUNT(lr) FROM LeaveRequest lr
        WHERE lr.employee.id = :empId
          AND lr.status = :status
          AND lr.startDate <= :date
          AND lr.endDate   >= :date
        """)
    long countByEmployeeIdAndStatusAndDateRange(@Param("empId") Long empId,
                                                @Param("status") String status,
                                                @Param("date") LocalDate date);

    @Query("""
        SELECT lr FROM LeaveRequest lr
        WHERE lr.employee.id = :empId
           OR (lr.employee.manager.id = :managerId AND lr.employee.department.id = :deptId)
        ORDER BY lr.createdAt DESC
        """)
    List<LeaveRequest> findByEmployeeIdOrManagerId(@Param("empId") Long empId,
                                                    @Param("managerId") Long managerId,
                                                    @Param("deptId") Long deptId);

    @Query("""
        SELECT DISTINCT lr FROM LeaveRequest lr
        WHERE lr.employee.id = :empId
           OR lr.employee.user.role = 'MANAGER'
           OR (lr.employee.user.role = 'EMPLOYEE' AND lr.employee.department.id = :hrDeptId)
           OR (lr.employee.user.role = 'EMPLOYEE'
               AND lr.employee.department.id <> :hrDeptId
               AND EXISTS (
                   SELECT w FROM LeaveApprovalWorkflow w
                   WHERE w.leaveRequest.id = lr.id
                     AND w.approver.id = lr.employee.manager.id
                     AND w.status = 'APPROVED'
               ))
           OR (lr.employee.user.role = 'INTERN' AND lr.employee.manager.id = :empId)
        ORDER BY lr.createdAt DESC
        """)
    List<LeaveRequest> findForHrManager(@Param("empId") Long empId,
                                         @Param("hrDeptId") Long hrDeptId);
}
