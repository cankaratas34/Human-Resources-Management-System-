package hrms.domain;

import java.math.BigDecimal;
import java.util.Objects;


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
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Role)) return false;
        Role that = (Role) o;
        if (id != null && that.id != null) return Objects.equals(id, that.id);
        Long deptId = department != null ? department.getId() : null;
        Long thatDeptId = that.department != null ? that.department.getId() : null;
        return Objects.equals(title, that.title) && Objects.equals(deptId, thatDeptId);
    }

    @Override
    public int hashCode() {
        if (id != null) return Objects.hash(id);
        Long deptId = department != null ? department.getId() : null;
        return Objects.hash(title, deptId);
    }

    @Override
    public String toString() { return title + " [" + department.getName() + "]"; }
}
