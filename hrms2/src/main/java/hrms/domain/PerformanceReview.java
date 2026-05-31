package hrms.domain;

import java.math.BigDecimal;
import java.time.LocalDate;

public class PerformanceReview {

    private Long       id;
    private Employee   employee;
    private Employee   reviewer;
    private String     reviewPeriod;      // "2026-Q1"
    private int        technicalScore;    // 1-5
    private int        softSkillsScore;   // 1-5
    private BigDecimal overallRating;     // STORED — sadece okunur
    private String     feedback;
    private LocalDate  reviewDate;
    private String     workflowStatus;    // PENDING_HR | APPROVED_FINAL | EDITED_FINAL | DIRECT_HR_FINAL
    private String     hrAction;          // APPROVE | EDIT | DIRECT_HR
    private Employee   submittedBy;
    private Employee   finalizedBy;

    private PerformanceReview(Builder b) {
        this.id              = b.id;
        this.employee        = b.employee;
        this.reviewer        = b.reviewer;
        this.reviewPeriod    = b.reviewPeriod;
        this.technicalScore  = b.technicalScore;
        this.softSkillsScore = b.softSkillsScore;
        this.feedback        = b.feedback;
        this.reviewDate      = b.reviewDate;
        this.workflowStatus  = b.workflowStatus;
        this.hrAction        = b.hrAction;
        this.submittedBy     = b.submittedBy;
        this.finalizedBy     = b.finalizedBy;
    }

    public Long       getId()                        { return id; }
    public void       setId(Long v)                  { this.id = v; }
    public Employee   getEmployee()                  { return employee; }
    public Employee   getReviewer()                  { return reviewer; }
    public String     getReviewPeriod()              { return reviewPeriod; }
    public int        getTechnicalScore()            { return technicalScore; }
    public int        getSoftSkillsScore()           { return softSkillsScore; }
    public BigDecimal getOverallRating()             { return overallRating; }
    public void       setOverallRating(BigDecimal v) { this.overallRating = v; } // Yalnizca DAO kullanir
    public String     getFeedback()                  { return feedback; }
    public void       setFeedback(String v)          { this.feedback = v; }
    public LocalDate  getReviewDate()                { return reviewDate; }
    public String     getWorkflowStatus()            { return workflowStatus; }
    public void       setWorkflowStatus(String v)    { this.workflowStatus = v; }
    public String     getHrAction()                  { return hrAction; }
    public void       setHrAction(String v)          { this.hrAction = v; }
    public Employee   getSubmittedBy()               { return submittedBy; }
    public void       setSubmittedBy(Employee v)     { this.submittedBy = v; }
    public Employee   getFinalizedBy()               { return finalizedBy; }
    public void       setFinalizedBy(Employee v)     { this.finalizedBy = v; }

    @Override
    public String toString() {
        return employee.getFullName() + " | " + reviewPeriod
             + " | T:" + technicalScore + " S:" + softSkillsScore
             + " | Overall: " + overallRating;
    }

    // ── Builder Deseni ───────────────────────────────────
    public static class Builder {
        private final Employee employee;
        private final Employee reviewer;
        private final String   reviewPeriod;
        private Long      id             = null;
        private int       technicalScore  = 0;
        private int       softSkillsScore = 0;
        private String    feedback        = "";
        private LocalDate reviewDate      = LocalDate.now();
        private String    workflowStatus  = "PENDING_HR";
        private String    hrAction        = null;
        private Employee  submittedBy     = null;
        private Employee  finalizedBy     = null;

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
        public Builder workflowStatus(String v){ this.workflowStatus = v; return this; }
        public Builder hrAction(String v)      { this.hrAction = v; return this; }
        public Builder submittedBy(Employee v) { this.submittedBy = v; return this; }
        public Builder finalizedBy(Employee v) { this.finalizedBy = v; return this; }

        public PerformanceReview build() {
            if (technicalScore == 0 || softSkillsScore == 0)
                throw new IllegalStateException("Both scores required (1-5)");
            return new PerformanceReview(this);
        }
    }
}
