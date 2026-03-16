package hrms.domain;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * PerformanceReview.java
 * package: hrms.domain
 * Week 4: Builder Pattern
 * Maps to: performance_reviews table
 *
 * STORED column: overall_rating = (technical + soft) / 2.0 (DB calculates)
 * DB constraint: UNIQUE (employee_id, review_period)
 * DB constraint: scores BETWEEN 1 AND 5
 */
public class PerformanceReview {

    private Long       id;
    private Employee   employee;
    private Employee   reviewer;
    private String     reviewPeriod;      // "2026-Q1"
    private int        technicalScore;    // 1-5
    private int        softSkillsScore;   // 1-5
    private BigDecimal overallRating;     // STORED — read only
    private String     feedback;
    private LocalDate  reviewDate;

    private PerformanceReview(Builder b) {
        this.id              = b.id;
        this.employee        = b.employee;
        this.reviewer        = b.reviewer;
        this.reviewPeriod    = b.reviewPeriod;
        this.technicalScore  = b.technicalScore;
        this.softSkillsScore = b.softSkillsScore;
        this.feedback        = b.feedback;
        this.reviewDate      = b.reviewDate;
    }

    public Long       getId()                        { return id; }
    public void       setId(Long v)                  { this.id = v; }
    public Employee   getEmployee()                  { return employee; }
    public Employee   getReviewer()                  { return reviewer; }
    public String     getReviewPeriod()              { return reviewPeriod; }
    public int        getTechnicalScore()            { return technicalScore; }
    public int        getSoftSkillsScore()           { return softSkillsScore; }
    public BigDecimal getOverallRating()             { return overallRating; }
    public void       setOverallRating(BigDecimal v) { this.overallRating = v; } // DAO only
    public String     getFeedback()                  { return feedback; }
    public void       setFeedback(String v)          { this.feedback = v; }
    public LocalDate  getReviewDate()                { return reviewDate; }

    @Override
    public String toString() {
        return employee.getFullName() + " | " + reviewPeriod
             + " | T:" + technicalScore + " S:" + softSkillsScore
             + " | Overall: " + overallRating;
    }

    // ── Builder Pattern ───────────────────────────────────
    public static class Builder {
        private final Employee employee;
        private final Employee reviewer;
        private final String   reviewPeriod;
        private Long      id             = null;
        private int       technicalScore  = 0;
        private int       softSkillsScore = 0;
        private String    feedback        = "";
        private LocalDate reviewDate      = LocalDate.now();

        public Builder(Employee employee, Employee reviewer, String period) {
            this.employee     = employee;
            this.reviewer     = reviewer;
            this.reviewPeriod = period;
        }

        public Builder id(Long v)              { this.id = v;            return this; }
        public Builder technicalScore(int v) {
            if (v < 1 || v > 5)
                throw new IllegalArgumentException("Technical score must be 1-5");
            this.technicalScore = v; return this;
        }
        public Builder softSkillsScore(int v) {
            if (v < 1 || v > 5)
                throw new IllegalArgumentException("Soft skills score must be 1-5");
            this.softSkillsScore = v; return this;
        }
        public Builder feedback(String v)      { this.feedback   = v; return this; }
        public Builder reviewDate(LocalDate v) { this.reviewDate = v; return this; }

        public PerformanceReview build() {
            if (technicalScore == 0 || softSkillsScore == 0)
                throw new IllegalStateException("Both scores required (1-5)");
            return new PerformanceReview(this);
        }
    }
}
