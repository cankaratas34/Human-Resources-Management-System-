package com.example.hrms.repository;

import com.example.hrms.entity.Department;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface DepartmentRepository extends GenericRepository<Department> {

	Optional<Department> findByCodeIgnoreCase(String code);

	List<Department> findByActiveTrueOrderByCodeAsc();
}
