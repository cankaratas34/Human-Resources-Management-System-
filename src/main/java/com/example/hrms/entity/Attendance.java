package com.example.hrms.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.temporal.ChronoUnit;

@Entity
@Table(name = "attendance",
        uniqueConstraints = @UniqueConstraint(columnNames = {"employee_id", "work_date"}))
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Attendance extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "employee_id", nullable = false)
    private Employee employee;

    @Column(name = "work_date", nullable = false)
    private LocalDate workDate;

    @Column(name = "clock_in")
    private LocalDateTime clockIn;

    @Column(name = "clock_out")
    private LocalDateTime clockOut;

    @Builder.Default
    @Column(nullable = false, length = 20)
    private String status = "present";

public long getLateMinutes() {
        if (clockIn == null) return 0;
        LocalTime workStart = LocalTime.of(8, 0);
        long diff = ChronoUnit.MINUTES.between(workStart, clockIn.toLocalTime());
        return diff > 0 ? diff : 0;
    }

    public LocalDateTime getCheckIn() { return clockIn; }
    public void setCheckIn(LocalDateTime v) { this.clockIn = v; }
    public LocalDateTime getCheckOut() { return clockOut; }
    public void setCheckOut(LocalDateTime v) { this.clockOut = v; }
}
