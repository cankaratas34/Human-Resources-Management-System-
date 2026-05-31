package com.example.hrms.specification;

import com.example.hrms.entity.Employee;
import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.List;

public final class EmployeeSpecification {

    private EmployeeSpecification() {
    }

    public static Specification<Employee> keyword(String keyword) {
        return (root, query, cb) -> {
            if (!StringUtils.hasText(keyword)) {
                return cb.conjunction();
            }
            String pattern = "%" + keyword.trim().toLowerCase() + "%";
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(cb.like(cb.lower(root.get("firstName")), pattern));
            predicates.add(cb.like(cb.lower(root.get("lastName")), pattern));
            predicates.add(cb.like(cb.lower(root.get("email")), pattern));
            var dep = root.join("department", JoinType.LEFT);
            predicates.add(cb.like(cb.lower(dep.get("name")), pattern));
            predicates.add(cb.like(cb.lower(dep.get("code")), pattern));
            return cb.or(predicates.toArray(Predicate[]::new));
        };
    }

    public static Specification<Employee> activeOnly(boolean activeOnly) {
        return (root, query, cb) -> {
            if (!activeOnly) return cb.conjunction();
            return cb.isTrue(root.get("active"));
        };
    }

    public static Specification<Employee> excludeSystemRole(String role) {
        return (root, query, cb) -> {
            if (!StringUtils.hasText(role)) return cb.conjunction();
            var userJoin = root.join("user", JoinType.LEFT);
            return cb.or(
                    cb.isNull(userJoin.get("role")),
                    cb.notEqual(userJoin.get("role"), role)
            );
        };
    }
}
