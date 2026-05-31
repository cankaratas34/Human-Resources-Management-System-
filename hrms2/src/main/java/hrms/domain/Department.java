package hrms.domain;

import java.util.Objects;

public class Department {

    public enum WorkType { OFFICE, REMOTE, HYBRID }

    private Long     id;
    private String   name;
    private String   location;
    private String   budgetCode;
    private WorkType workType;
    private boolean  isActive;
    private Employee manager;   // manager_id dis anahtari (bos olabilir)

    public Department(String name, String location,
                      String budgetCode, WorkType workType) {
        this.name       = name;
        this.location   = location;
        this.budgetCode = budgetCode;
        this.workType   = workType;
        this.isActive   = true;
    }

    public Department(String name, String location, String budgetCode) {
        this(name, location, budgetCode, WorkType.HYBRID);
    }

    public Long     getId()                 { return id; }
    public void     setId(Long v)           { this.id = v; }
    public String   getName()               { return name; }
    public void     setName(String v)       { this.name = v; }
    public String   getLocation()           { return location; }
    public void     setLocation(String v)   { this.location = v; }
    public String   getBudgetCode()         { return budgetCode; }
    public void     setBudgetCode(String v) { this.budgetCode = v; }
    public WorkType getWorkType()           { return workType; }
    public void     setWorkType(WorkType v) { this.workType = v; }
    public boolean  isActive()              { return isActive; }
    public void     setActive(boolean v)    { this.isActive = v; }
    public Employee getManager()            { return manager; }
    public void     setManager(Employee v)  { this.manager = v; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Department)) return false;
        Department that = (Department) o;
        if (id != null && that.id != null) return Objects.equals(id, that.id);
        return Objects.equals(name, that.name) && Objects.equals(location, that.location);
    }

    @Override
    public int hashCode() {
        return id != null ? Objects.hash(id) : Objects.hash(name, location);
    }

    @Override
    public String toString() { return name + " (" + location + ")"; }
}
