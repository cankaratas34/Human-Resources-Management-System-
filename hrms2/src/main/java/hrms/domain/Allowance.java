package hrms.domain;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Allowance.java
 * package: hrms.domain
 * Maps to: allowances table
 * Food allowance, travel allowance, etc.
 */
public class Allowance {

    private Long       id;
    private Employee   employee;
    private String     allowanceType;
    private BigDecimal amount;
    private LocalDate  issueDate;

    public Allowance(Employee employee, String allowanceType,
                     BigDecimal amount, LocalDate issueDate) {
        if (amount.compareTo(BigDecimal.ZERO) <= 0)
            throw new IllegalArgumentException("Amount must be > 0");
        this.employee      = employee;
        this.allowanceType = allowanceType;
        this.amount        = amount;
        this.issueDate     = issueDate;
    }

    public Allowance(Employee employee, String allowanceType,
                     double amount, LocalDate issueDate) {
        this(employee, allowanceType, BigDecimal.valueOf(amount), issueDate);
    }

    public Long       getId()                  { return id; }
    public void       setId(Long v)            { this.id = v; }
    public Employee   getEmployee()            { return employee; }
    public String     getAllowanceType()        { return allowanceType; }
    public void       setAllowanceType(String v){ this.allowanceType = v; }
    public BigDecimal getAmount()              { return amount; }
    public void       setAmount(BigDecimal v)  { this.amount = v; }
    public LocalDate  getIssueDate()           { return issueDate; }
    public void       setIssueDate(LocalDate v){ this.issueDate = v; }

    @Override
    public String toString() {
        return allowanceType + ": " + amount + " (" + issueDate + ")";
    }
}
