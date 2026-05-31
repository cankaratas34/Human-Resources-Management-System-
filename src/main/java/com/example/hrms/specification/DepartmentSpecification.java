package com.example.hrms.specification;

import com.example.hrms.entity.Department;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.List;

public final class DepartmentSpecification {

	private DepartmentSpecification() {
	}

	public static Specification<Department> keyword(String keyword) {
		return (root, query, cb) -> {
			if (!StringUtils.hasText(keyword)) {
				return cb.conjunction();
			}
			String pattern = "%" + keyword.trim().toLowerCase() + "%";
			List<Predicate> predicates = new ArrayList<>();
			predicates.add(cb.like(cb.lower(root.get("code")), pattern));
			predicates.add(cb.like(cb.lower(root.get("name")), pattern));
			return cb.or(predicates.toArray(Predicate[]::new));
		};
	}
}
