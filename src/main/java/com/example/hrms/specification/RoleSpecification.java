package com.example.hrms.specification;

import com.example.hrms.entity.Role;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.List;

public final class RoleSpecification {

    private RoleSpecification() {
    }

    public static Specification<Role> filter(String keyword, Long departmentId) {
        return Specification
                .where(hasKeyword(keyword))
                .and(hasDepartment(departmentId));
    }

    private static Specification<Role> hasKeyword(String keyword) {
        return (root, query, cb) -> {
            if (!StringUtils.hasText(keyword)) return cb.conjunction();
            String pattern = "%" + keyword.trim().toLowerCase() + "%";
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(cb.like(cb.lower(root.get("title")), pattern));
            return cb.or(predicates.toArray(Predicate[]::new));
        };
    }

    private static Specification<Role> hasDepartment(Long departmentId) {
        return (root, query, cb) -> {
            if (departmentId == null) return cb.conjunction();
            return cb.equal(root.get("department").get("id"), departmentId);
        };
    }
}
