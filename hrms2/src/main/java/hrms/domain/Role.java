package hrms.domain;

import java.math.BigDecimal;

/**
 * Role.java
 * package: hrms.domain
 * Maps to: roles table
 */
public class Role {

    private Long       id;
    private String     title;
    private Department department;
    private BigDecimal baseSalaryMin;
    private BigDecimal baseSalaryMax;
    private String     jobDescription;
    private boolean    isActive;

    public Role(String title, Department department,
                BigDecimal min, BigDecimal max, String jobDescription) {
        if (max.compareTo(min) < 0)
            throw new IllegalArgumentException("max salary must be >= min salary");
        this.title          = title;
        this.department     = department;
        this.baseSalaryMin  = min;
        this.baseSalaryMax  = max;
        this.jobDescription = jobDescription;
        this.isActive       = true;
    }

    public Long       getId()                        { return id; }
    public void       setId(Long v)                  { this.id = v; }
    public String     getTitle()                     { return title; }
    public void       setTitle(String v)             { this.title = v; }
    public Department getDepartment()                { return department; }
    public void       setDepartment(Department v)    { this.department = v; }
    public BigDecimal getBaseSalaryMin()             { return baseSalaryMin; }
    public BigDecimal getBaseSalaryMax()             { return baseSalaryMax; }
    public String     getJobDescription()            { return jobDescription; }
    public void       setJobDescription(String v)    { this.jobDescription = v; }
    public boolean    isActive()                     { return isActive; }
    public void       setActive(boolean v)           { this.isActive = v; }

    @Override
    public String toString() { return title + " [" + department.getName() + "]"; }
}
