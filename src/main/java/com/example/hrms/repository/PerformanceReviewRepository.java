package com.example.hrms.repository;

import com.example.hrms.entity.PerformanceReview;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface PerformanceReviewRepository extends GenericRepository<PerformanceReview> {

    List<PerformanceReview> findByEmployeeId(Long employeeId);

    List<PerformanceReview> findByReviewerId(Long reviewerId);

    Optional<PerformanceReview> findByEmployee_IdAndReviewPeriodAndReviewYear(
            Long employeeId, String reviewPeriod, short reviewYear);

    @Query("""
        SELECT pr FROM PerformanceReview pr
        WHERE pr.employee.id = :empId
           OR (pr.employee.manager.id = :managerId AND pr.employee.department.id = :deptId)
        ORDER BY pr.reviewYear DESC, pr.reviewPeriod DESC
        """)
    List<PerformanceReview> findByEmployeeIdOrManagerId(@Param("empId") Long empId,
                                                         @Param("managerId") Long managerId,
                                                         @Param("deptId") Long deptId);

    @Query("""
        SELECT pr FROM PerformanceReview pr
        WHERE pr.employee.id = :empId
           OR pr.employee.user.role = 'MANAGER'
           OR (pr.employee.user.role IN ('EMPLOYEE','INTERN')
               AND pr.employee.department.id = :myDeptId)
        ORDER BY pr.reviewYear DESC, pr.reviewPeriod DESC
        """)
    List<PerformanceReview> findForHrManager(@Param("empId") Long empId,
                                              @Param("myDeptId") Long myDeptId);

    Optional<PerformanceReview> findTopByEmployee_IdOrderByReviewYearDescReviewPeriodDesc(Long empId);
}
