package com.example.hrms.repository;

import com.example.hrms.entity.ProjectMember;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ProjectMemberRepository extends GenericRepository<ProjectMember> {

    List<ProjectMember> findByProjectId(Long projectId);
    List<ProjectMember> findByEmployeeId(Long employeeId);
    Optional<ProjectMember> findByProjectIdAndEmployeeId(Long projectId, Long employeeId);
    void deleteByProjectIdAndEmployeeId(Long projectId, Long employeeId);
    int countByProjectId(Long projectId);

    boolean existsByProjectIdAndEmployeeId(Long projectId, Long employeeId);

    @Query("""
        SELECT COUNT(pm) FROM ProjectMember pm
        JOIN pm.project p
        WHERE pm.employee.id = :empId
          AND LOWER(p.status) IN ('active','pending')
          AND p.active = true
        """)
    long countActiveProjectsForEmployee(@Param("empId") Long empId);

    long countByProjectIdAndRoleInProject(Long projectId, String roleInProject);

    @Query("""
        SELECT COUNT(pm) FROM ProjectMember pm
        WHERE pm.project.id = :projectId
          AND pm.roleInProject = 'Ekip Lideri'
          AND pm.employee.id <> :excludeEmpId
        """)
    long countOtherLeaders(@Param("projectId") Long projectId, @Param("excludeEmpId") Long excludeEmpId);
}
