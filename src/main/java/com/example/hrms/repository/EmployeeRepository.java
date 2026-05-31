package com.example.hrms.repository;

import com.example.hrms.entity.Employee;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface EmployeeRepository extends GenericRepository<Employee> {

    boolean existsByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCaseAndIdNot(String email, Long id);

    long countByDepartment_Id(Long departmentId);

    Optional<Employee> findByEmailIgnoreCase(String email);

    Optional<Employee> findByUser_Id(Long userId);

    Optional<Employee> findByUser_UsernameIgnoreCase(String username);

    List<Employee> findByDepartment_Id(Long departmentId);

    List<Employee> findByManager_Id(Long managerId);

    @Query("SELECT e FROM Employee e WHERE e.user.role = :role")
    List<Employee> findBySystemRole(@Param("role") String role);

    @Query("SELECT e FROM Employee e WHERE e.user.role = :role AND e.manager IS NULL")
    List<Employee> findBySystemRoleAndManagerIsNull(@Param("role") String role);

    @Query("SELECT e FROM Employee e WHERE e.user.role = :role AND e.manager IS NOT NULL")
    List<Employee> findBySystemRoleAndManagerIsNotNull(@Param("role") String role);

    Optional<Employee> findFirstByUser_RoleAndActiveTrue(String role);

    List<Employee> findByActiveTrueOrderByLastNameAscFirstNameAsc();

    List<Employee> findTop5ByActiveTrueOrderByHireDateDesc();

    @Query("""
        SELECT e FROM Employee e
        WHERE e.active = true
          AND ((e.manager.id = :reviewerId)
               OR (e.user.role = 'INTERN' AND e.department.id = :deptId AND e.id <> :reviewerId))
        ORDER BY e.lastName ASC, e.firstName ASC
        """)
    List<Employee> findReviewableByManager(@Param("reviewerId") Long reviewerId,
                                            @Param("deptId") Long deptId);

    @Query("""
        SELECT e FROM Employee e
        WHERE e.active = true
          AND ((e.user.role = 'MANAGER')
               OR (e.user.role IN ('EMPLOYEE','INTERN')
                   AND e.department.id = :hrDeptId AND e.id <> :reviewerId))
        ORDER BY e.lastName ASC, e.firstName ASC
        """)
    List<Employee> findReviewableByHrManager(@Param("hrDeptId") Long hrDeptId,
                                              @Param("reviewerId") Long reviewerId);

    @Query("""
        SELECT COUNT(e) FROM Employee e
        WHERE e.user.role = 'MANAGER'
          AND e.active = true
          AND e.department.id = :deptId
          AND e.id <> :excludeId
        """)
    long countActiveManagersByDepartment(@Param("deptId") Long deptId,
                                          @Param("excludeId") Long excludeId);

    @Query("SELECT e FROM Employee e WHERE e.user.role IN ('MANAGER', 'HR_MANAGER') AND e.active = true AND e.department.id = :deptId")
    Optional<Employee> findActiveManagerByDepartment(@Param("deptId") Long deptId);

    @Query("""
        SELECT e FROM Employee e
        WHERE e.active = true
          AND e.department.id = :deptId
          AND e.id <> :excludeId
        ORDER BY e.lastName ASC, e.firstName ASC
        """)
    List<Employee> findActiveDepartmentMembersExcluding(@Param("deptId") Long deptId,
                                                        @Param("excludeId") Long excludeId);

    default Optional<Employee> findByUsernameIgnoreCase(String username) {
        return findByUser_UsernameIgnoreCase(username);
    }
}
