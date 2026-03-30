package hrms.domain;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Employee.java  —  extends Person
 * package: hrms.domain
 *
 * Week 2: Inheritance  — extends Person
 * Week 4: Builder Pattern — 19 fields, readable construction
 *
 * employment_status: FULL_TIME | PART_TIME | INTERN | CONTRACTOR
 * system_role:       ADMIN | HR | MANAGER | EMPLOYEE
 */
public class Employee extends Person {

    private LocalDate     hireDate;
    private BigDecimal    baseSalary;
    private String        employmentStatus;
    private Department    department;
    private Role          role;
    private Employee      manager;
    private String        profileImagePath;
    private String        username;
    private String        passwordHash;
    private String        systemRole;
    private boolean       isActive;
    private LocalDateTime createdAt;

    // Private — only Builder creates instances
    protected Employee(Builder b) {
        super(b.id, b.firstName, b.lastName, b.nationalId, b.email,
              b.phone, b.gender, b.birthDate, b.bloodType, b.address);
        this.hireDate         = b.hireDate;
        this.baseSalary       = b.baseSalary;
        this.employmentStatus = b.employmentStatus;
        this.department       = b.department;
        this.role             = b.role;
        this.manager          = b.manager;
        this.profileImagePath = b.profileImagePath;
        this.username         = b.username;
        this.passwordHash     = b.passwordHash;
        this.systemRole       = b.systemRole;
        this.isActive         = true;
        this.createdAt        = LocalDateTime.now();
    }

    @Override
    public String getInfo() {
        return "[" + systemRole + "] " + getFullName()
             + " | " + role.getTitle()
             + " | " + department.getName();
    }
    public void setId(Long id) {
        this.id = id;
    }

    // Getters & Setters
    public LocalDate     getHireDate()               { return hireDate; }
    public void          setHireDate(LocalDate v)     { this.hireDate = v; }
    public BigDecimal    getBaseSalary()              { return baseSalary; }
    public void          setBaseSalary(BigDecimal v)  { this.baseSalary = v; }
    public String        getEmploymentStatus()        { return employmentStatus; }
    public void          setEmploymentStatus(String v){ this.employmentStatus = v; }
    public Department    getDepartment()              { return department; }
    public void          setDepartment(Department v)  { this.department = v; }
    public Role          getRole()                    { return role; }
    public void          setRole(Role v)              { this.role = v; }
    public Employee      getManager()                 { return manager; }
    public void          setManager(Employee v)       { this.manager = v; }
    public String        getProfileImagePath()        { return profileImagePath; }
    public void          setProfileImagePath(String v){ this.profileImagePath = v; }
    public String        getUsername()                { return username; }
    public void          setUsername(String v)        { this.username = v; }
    public String        getPasswordHash()            { return passwordHash; }
    public void          setPasswordHash(String v)    { this.passwordHash = v; }
    public String        getSystemRole()              { return systemRole; }
    public void          setSystemRole(String v)      { this.systemRole = v; }
    public boolean       isActive()                   { return isActive; }
    public void          setActive(boolean v)         { this.isActive = v; }
    public LocalDateTime getCreatedAt()               { return createdAt; }
    public void          setCreatedAt(LocalDateTime v){ this.createdAt = v; }

    // =========================================================
    // Week 4 — BUILDER PATTERN
    // =========================================================
    public static class Builder {

        // Required
        private final String nationalId;
        private final String email;

        // Optional with defaults
        private Long       id               = null;
        private String     firstName        = "";
        private String     lastName         = "";
        private String     phone            = null;
        private String     gender           = "OTHER";
        private LocalDate  birthDate        = LocalDate.of(1990, 1, 1);
        private String     bloodType        = null;
        private String     address          = null;
        private LocalDate  hireDate         = LocalDate.now();
        private BigDecimal baseSalary       = BigDecimal.ZERO;
        private String     employmentStatus = "FULL_TIME";
        private Department department       = null;
        private Role       role             = null;
        private Employee   manager          = null;
        private String     profileImagePath = null;
        private String     username         = "";
        private String     passwordHash     = "";
        private String     systemRole       = "EMPLOYEE";

        public Builder(String nationalId, String email) {
            this.nationalId = nationalId;
            this.email      = email;
        }

        public Builder id(Long v)                { this.id = v;               return this; }
        public Builder firstName(String v)       { this.firstName = v;        return this; }
        public Builder lastName(String v)        { this.lastName = v;         return this; }
        public Builder phone(String v)           { this.phone = v;            return this; }
        public Builder gender(String v)          { this.gender = v;           return this; }
        public Builder birthDate(LocalDate v)    { this.birthDate = v;        return this; }
        public Builder bloodType(String v)       { this.bloodType = v;        return this; }
        public Builder address(String v)         { this.address = v;          return this; }
        public Builder hireDate(LocalDate v)     { this.hireDate = v;         return this; }
        public Builder baseSalary(BigDecimal v)  { this.baseSalary = v;       return this; }
        public Builder baseSalary(double v)      { this.baseSalary = BigDecimal.valueOf(v); return this; }
        public Builder employmentStatus(String v){ this.employmentStatus = v; return this; }
        public Builder department(Department v)  { this.department = v;       return this; }
        public Builder role(Role v)              { this.role = v;             return this; }
        public Builder manager(Employee v)       { this.manager = v;          return this; }
        public Builder profileImagePath(String v){ this.profileImagePath = v; return this; }
        public Builder username(String v)        { this.username = v;         return this; }
        public Builder passwordHash(String v)    { this.passwordHash = v;     return this; }
        public Builder systemRole(String v)      { this.systemRole = v;       return this; }

        public Employee build() {
            if (firstName.isBlank())  throw new IllegalStateException("firstName required");
            if (lastName.isBlank())   throw new IllegalStateException("lastName required");
            if (department == null)   throw new IllegalStateException("department required");
            if (role == null)         throw new IllegalStateException("role required");
            if (username.isBlank())   throw new IllegalStateException("username required");
            return new Employee(this);
        }
    }
}
