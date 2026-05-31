package com.example.hrms.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;
import java.time.LocalTime;

@Entity
@Table(name = "shifts")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Shift extends BaseEntity {

    @Column(nullable = false, unique = true, length = 50)
    private String name;

    @Column(name = "start_time", nullable = false)
    private LocalTime startTime;

    @Column(name = "end_time", nullable = false)
    private LocalTime endTime;

    @Builder.Default
    @Column(name = "working_model", nullable = false, length = 20)
    private String workingModel = "OFFICE";

    @Builder.Default
    @Column(name = "is_active", nullable = false)
    private boolean active = true;

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @Version
    private Integer version;

    @PrePersist
    protected void onCreate() {
        if (createdAt == null) createdAt = LocalDateTime.now();
        if (workingModel == null) workingModel = "OFFICE";
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }

    @jakarta.persistence.Transient
    public String getDurationLabel() {
        if (startTime == null || endTime == null) return "-";
        long minutes = java.time.Duration.between(startTime, endTime).toMinutes();
        if (minutes < 0) minutes += 24 * 60;
        long hours = minutes / 60;
        long mins  = minutes % 60;
        return mins == 0 ? hours + " saat" : hours + " saat " + mins + " dk";
    }

    public String getWorkType() { return workingModel; }
    public void setWorkType(String v) { this.workingModel = v; }
    public Integer getBreakMinutes() { return null; }
    public void setBreakMinutes(Integer v) { }
    public Integer getGraceMinutes() { return null; }
    public void setGraceMinutes(Integer v) { }
}
