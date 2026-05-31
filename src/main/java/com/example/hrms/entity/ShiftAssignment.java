package com.example.hrms.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "employee_shifts",
        uniqueConstraints = @UniqueConstraint(columnNames = {"employee_id", "shift_date"}))
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ShiftAssignment extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "employee_id", nullable = false)
    private Employee employee;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "shift_id", nullable = false)
    private Shift shift;

    @Column(name = "shift_date", nullable = false)
    private LocalDate shiftDate;

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        if (createdAt == null) createdAt = LocalDateTime.now();
    }

    public LocalDate getEffectiveFrom() { return shiftDate; }
    public void setEffectiveFrom(LocalDate v) { this.shiftDate = v; }
    public LocalDate getEffectiveTo() { return null; }
    public void setEffectiveTo(LocalDate v) { }
    public boolean isActive() { return true; }
    public void setActive(boolean v) { }
}
