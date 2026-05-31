package com.example.hrms.entity;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;

@Entity
@Table(name = "expense_category_limits",
        uniqueConstraints = @UniqueConstraint(columnNames = {"role", "category"}))
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ExpenseCategoryLimit extends BaseEntity {

    @Column(nullable = false, length = 20)
    private String role;

    @Column(nullable = false, length = 50)
    private String category;

    @Column(name = "max_amount", nullable = false, precision = 12, scale = 2)
    private BigDecimal maxAmount;

    @Builder.Default
    @Column(name = "is_allowed", nullable = false)
    private boolean allowed = true;
}
