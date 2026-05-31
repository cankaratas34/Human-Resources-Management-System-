package com.example.hrms.repository;

import com.example.hrms.entity.Project;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;

@Repository
public interface ProjectRepository extends GenericRepository<Project> {

    boolean existsByName(String name);
    boolean existsByNameAndIdNot(String name, Long id);

    List<Project> findByDepartmentId(Long departmentId);
    List<Project> findByStatus(String status);
    List<Project> findAllByOrderByStartDateDesc();

    @Query("SELECT p FROM Project p WHERE LOWER(p.status) IN ('active','pending') AND p.endDate < :today")
    List<Project> findExpiredProjects(@Param("today") LocalDate today);

    @Query("SELECT p FROM Project p WHERE p.department.id = :deptId ORDER BY p.startDate DESC")
    List<Project> findByDepartmentForManager(@Param("deptId") Long deptId);

    @Query("""
        SELECT DISTINCT p FROM Project p
        LEFT JOIN p.members m
        WHERE p.department.id = :deptId
           OR m.employee.id = :empId
        ORDER BY p.startDate DESC
        """)
    List<Project> findForEmployee(@Param("deptId") Long deptId, @Param("empId") Long empId);

    @Query("SELECT p FROM Project p JOIN p.members m WHERE m.employee.id = :empId ORDER BY p.startDate DESC")
    List<Project> findForIntern(@Param("empId") Long empId);
}
