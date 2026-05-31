package com.example.hrms.repository;

import com.example.hrms.entity.ExpenseCategoryLimit;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ExpenseCategoryLimitRepository extends GenericRepository<ExpenseCategoryLimit> {

    List<ExpenseCategoryLimit> findByRoleOrderByCategoryAsc(String role);

    Optional<ExpenseCategoryLimit> findByRoleAndCategory(String role, String category);
}
