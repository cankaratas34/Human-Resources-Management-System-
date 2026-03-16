package hrms.domain;

import java.time.LocalDate;

/**
 * Internship.java
 * package: hrms.domain
 * Week 4: Builder Pattern
 * Maps to: internships table — 1:1 with employees
 *
 * Rule: Only INTERN employees can have an internship record.
 *       Enforced both here (Builder) and in DB (trg_internship_check).
 */
public class Internship {

    private Long      id;
    private Employee  employee;
    private String    universityName;
    private String    departmentName;
    private String    studentNumber;
    private Employee  supervisor;
    private LocalDate startDate;
    private LocalDate endDate;
    private String    status;           // ACTIVE | COMPLETED | CANCELLED
    private String    performanceNote;

    private Internship(Builder b) {
        this.id              = b.id;
        this.employee        = b.employee;
        this.universityName  = b.universityName;
        this.departmentName  = b.departmentName;
        this.studentNumber   = b.studentNumber;
        this.supervisor      = b.supervisor;
        this.startDate       = b.startDate;
        this.endDate         = b.endDate;
        this.status          = b.status;
        this.performanceNote = b.performanceNote;
    }

    public Long      getId()                         { return id; }
    public void      setId(Long v)                   { this.id = v; }
    public Employee  getEmployee()                   { return employee; }
    public String    getUniversityName()             { return universityName; }
    public void      setUniversityName(String v)     { this.universityName = v; }
    public String    getDepartmentName()             { return departmentName; }
    public void      setDepartmentName(String v)     { this.departmentName = v; }
    public String    getStudentNumber()              { return studentNumber; }
    public Employee  getSupervisor()                 { return supervisor; }
    public void      setSupervisor(Employee v)       { this.supervisor = v; }
    public LocalDate getStartDate()                  { return startDate; }
    public LocalDate getEndDate()                    { return endDate; }
    public String    getStatus()                     { return status; }
    public void      setStatus(String v)             { this.status = v; }
    public String    getPerformanceNote()            { return performanceNote; }
    public void      setPerformanceNote(String v)    { this.performanceNote = v; }

    @Override
    public String toString() {
        return employee.getFullName() + " @ " + universityName + " [" + status + "]";
    }

    // ── Builder Pattern ───────────────────────────────────
    public static class Builder {
        private final Employee employee;
        private final String   universityName;
        private Long      id              = null;
        private String    departmentName  = null;
        private String    studentNumber   = null;
        private Employee  supervisor      = null;
        private LocalDate startDate       = null;
        private LocalDate endDate         = null;
        private String    status          = "ACTIVE";
        private String    performanceNote = null;

        public Builder(Employee employee, String universityName) {
            if (!"INTERN".equals(employee.getEmploymentStatus()))
                throw new IllegalArgumentException(
                    "Only INTERN employees. "
                    + employee.getFullName() + " is " + employee.getEmploymentStatus());
            this.employee       = employee;
            this.universityName = universityName;
        }

        public Builder id(Long v)               { this.id = v;             return this; }
        public Builder departmentName(String v)  { this.departmentName = v; return this; }
        public Builder studentNumber(String v)   { this.studentNumber = v;  return this; }
        public Builder supervisor(Employee v)    { this.supervisor = v;     return this; }
        public Builder performanceNote(String v) { this.performanceNote = v;return this; }
        public Builder status(String v)          { this.status = v;         return this; }
        public Builder dates(LocalDate s, LocalDate e) {
            if (e.isBefore(s))
                throw new IllegalArgumentException("End date before start date");
            this.startDate = s; this.endDate = e; return this;
        }

        public Internship build() {
            if (startDate == null || endDate == null)
                throw new IllegalStateException("Start and end dates required");
            return new Internship(this);
        }
    }
}
