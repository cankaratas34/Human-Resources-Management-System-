package hrms.domain;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Project.java
 * package: hrms.domain
 * Maps to: projects table
 * IJCRT reference: "Create/Manage Projects" module
 */
public class Project {

    private Long       id;
    private String     title;
    private String     description;
    private LocalDate  startDate;
    private LocalDate  deadline;
    private BigDecimal budget;
    private Department department;
    private String     status;   // PENDING | IN_PROGRESS | COMPLETED | ON_HOLD
    private boolean    isActive;

    public Project(String title, Department department,
                   LocalDate startDate, LocalDate deadline) {
        if (deadline.isBefore(startDate))
            throw new IllegalArgumentException("Deadline cannot be before startDate");
        this.title      = title;
        this.department = department;
        this.startDate  = startDate;
        this.deadline   = deadline;
        this.status     = "PENDING";
        this.isActive   = true;
        this.budget     = BigDecimal.ZERO;
    }

    public Long       getId()                    { return id; }
    public void       setId(Long v)              { this.id = v; }
    public String     getTitle()                 { return title; }
    public void       setTitle(String v)         { this.title = v; }
    public String     getDescription()           { return description; }
    public void       setDescription(String v)   { this.description = v; }
    public LocalDate  getStartDate()             { return startDate; }
    public LocalDate  getDeadline()              { return deadline; }
    public BigDecimal getBudget()                { return budget; }
    public void       setBudget(BigDecimal v)    { this.budget = v; }
    public void       setBudget(double v)        { this.budget = BigDecimal.valueOf(v); }
    public Department getDepartment()            { return department; }
    public void       setDepartment(Department v){ this.department = v; }
    public String     getStatus()                { return status; }
    public void       setStatus(String v)        { this.status = v; }
    public boolean    isActive()                 { return isActive; }
    public void       setActive(boolean v)       { this.isActive = v; }

    @Override
    public String toString() {
        return title + " [" + status + "] due: " + deadline;
    }
}
