package com.example.hrms.specification;

import com.example.hrms.entity.LeaveRequest;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.List;

public final class LeaveRequestSpecification {

    private LeaveRequestSpecification() {
    }

    public static Specification<LeaveRequest> filter(String status, String leaveType, Long employeeId) {
        return forPage(status, null, employeeId);
    }

    public static Specification<LeaveRequest> forPage(String status, String keyword, Long employeeId) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (StringUtils.hasText(status) && !"ALL".equalsIgnoreCase(status)) {
                predicates.add(cb.equal(root.get("status"), status.toUpperCase()));
            }
            if (StringUtils.hasText(keyword)) {
                String pattern = "%" + keyword.trim().toLowerCase() + "%";
                var emp = root.get("employee");
                predicates.add(cb.or(
                        cb.like(cb.lower(emp.get("firstName")), pattern),
                        cb.like(cb.lower(emp.get("lastName")),  pattern)
                ));
            }
            if (employeeId != null) {
                predicates.add(cb.equal(root.get("employee").get("id"), employeeId));
            }
            return cb.and(predicates.toArray(Predicate[]::new));
        };
    }
}
