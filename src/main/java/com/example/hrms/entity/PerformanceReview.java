package com.example.hrms.entity;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "performance_reviews",
        uniqueConstraints = @UniqueConstraint(columnNames = {"employee_id", "review_period", "review_year"}))
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PerformanceReview extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "employee_id", nullable = false)
    private Employee employee;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "reviewer_id", nullable = false)
    private Employee reviewer;

    @Column(name = "review_date", nullable = false)
    private LocalDate reviewDate;

    @Column(nullable = false, precision = 3, scale = 2)
    private BigDecimal score;

    @Column(name = "review_period", nullable = false, length = 20)
    private String reviewPeriod;

    @Column(name = "review_year", nullable = false)
    private short reviewYear;

    @Builder.Default
    @Column(name = "is_intern_review", nullable = false)
    private boolean internReview = false;

    @Column(length = 500)
    private String notes;

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @Version
    private Integer version;

    @PrePersist
    protected void onCreate() {
        if (createdAt == null) createdAt = LocalDateTime.now();
        if (reviewDate == null) reviewDate = LocalDate.now();
        if (reviewYear == 0) reviewYear = (short) reviewDate.getYear();
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }

    public int getTechnicalScore() { return score != null ? score.intValue() : 0; }
    public void setTechnicalScore(int v) { this.score = BigDecimal.valueOf(v); }
    public int getSoftSkillsScore() { return score != null ? score.intValue() : 0; }
    public void setSoftSkillsScore(int v) {  }
    public BigDecimal getOverallRating() { return score; }
}
