package com.example.hrms.entity;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;

@Entity
@Table(name = "leave_balances",
        uniqueConstraints = @UniqueConstraint(columnNames = {"employee_id", "leave_type", "year"}))
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class LeaveBalance extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "employee_id", nullable = false)
    private Employee employee;

    @Column(name = "leave_type", nullable = false, length = 20)
    private String leaveType;

    @Column(nullable = false)
    private short year;

    @Builder.Default
    @Column(name = "total_entitlement", nullable = false, precision = 5, scale = 1)
    private BigDecimal totalEntitlement = BigDecimal.ZERO;

    @Builder.Default
    @Column(name = "used_days", nullable = false, precision = 5, scale = 1)
    private BigDecimal usedDays = BigDecimal.ZERO;

    @Column(name = "remaining_days", insertable = false, updatable = false, precision = 5, scale = 1)
    private BigDecimal remainingDays;

    public int getTotalDays() {
        return totalEntitlement != null ? totalEntitlement.intValue() : 0;
    }
    public void setTotalDays(int v) { this.totalEntitlement = BigDecimal.valueOf(v); }
    public int getAvailableDays() {
        if (remainingDays != null) return remainingDays.intValue();
        if (totalEntitlement != null && usedDays != null)
            return totalEntitlement.subtract(usedDays).intValue();
        return totalEntitlement != null ? totalEntitlement.intValue() : 0;
    }
}
