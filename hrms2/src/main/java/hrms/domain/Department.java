package hrms.domain;

/**
 * Department.java
 * package: hrms.domain
 * Maps to: departments table
 */
public class Department {

    public enum WorkType { OFFICE, REMOTE, HYBRID }

    private Long     id;
    private String   name;
    private String   location;
    private String   budgetCode;
    private WorkType workType;
    private boolean  isActive;
    private Employee manager;   // manager_id FK (nullable)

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
    public String toString() { return name + " (" + location + ")"; }
}
