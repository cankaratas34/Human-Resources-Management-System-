package com.example.hrms.specification;

import com.example.hrms.entity.Shift;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.List;

public final class ShiftSpecification {

    private ShiftSpecification() {
    }

    public static Specification<Shift> forPage(String keyword, String workType, Boolean active) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (StringUtils.hasText(keyword)) {
                String pattern = "%" + keyword.trim().toLowerCase() + "%";
                predicates.add(cb.like(cb.lower(root.get("name")), pattern));
            }
            if (StringUtils.hasText(workType) && !"ALL".equals(workType)) {
                predicates.add(cb.equal(root.get("workingModel"), workType));
            }
            if (active != null) {
                predicates.add(cb.equal(root.get("active"), active));
            }
            return cb.and(predicates.toArray(Predicate[]::new));
        };
    }
}
