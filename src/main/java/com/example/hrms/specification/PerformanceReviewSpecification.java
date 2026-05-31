package com.example.hrms.specification;

import com.example.hrms.entity.PerformanceReview;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.List;

public final class PerformanceReviewSpecification {

    private PerformanceReviewSpecification() {
    }

    public static Specification<PerformanceReview> forPage(String keyword) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (StringUtils.hasText(keyword)) {
                String pattern = "%" + keyword.trim().toLowerCase() + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("employee").get("firstName")), pattern),
                        cb.like(cb.lower(root.get("employee").get("lastName")), pattern),
                        cb.like(cb.lower(root.get("reviewer").get("firstName")), pattern),
                        cb.like(cb.lower(root.get("reviewer").get("lastName")), pattern)
                ));
            }
            return cb.and(predicates.toArray(Predicate[]::new));
        };
    }

    public static Specification<PerformanceReview> filter(String period, String workflowStatus, Long employeeId) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (StringUtils.hasText(period)) {
                predicates.add(cb.equal(root.get("reviewPeriod"), period));
            }
            if (employeeId != null) {
                predicates.add(cb.equal(root.get("employee").get("id"), employeeId));
            }
            return cb.and(predicates.toArray(Predicate[]::new));
        };
    }
}
