package com.example.hrms.repository;

import com.example.hrms.entity.Role;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface RoleRepository extends GenericRepository<Role> {

    List<Role> findByActiveTrue();

    List<Role> findByDepartmentId(Long departmentId);

    Optional<Role> findByTitleIgnoreCase(String title);

    boolean existsByTitleIgnoreCase(String title);
}
