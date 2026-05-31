package hrms.domain;

import java.time.LocalDate;
import java.time.LocalDateTime;

public class Expense {

    private Long          id;
    private Employee      employee;
    private String        description;
    private double        amount;
    private LocalDate     expenseDate;
    private String        category;      // Kategori: TRAVEL, MEAL, SUPPLIES, ACCOMMODATION, OTHER
    private String        status;        // Durum: PENDING, APPROVED, REJECTED, REIMBURSED
    private String        approverNotes; // Yonetici onay notlari
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public Expense() {}

    public Expense(Employee employee, String description, double amount,
                   LocalDate expenseDate, String category) {
        this.employee = employee;
        this.description = description;
        this.amount = amount;
        this.expenseDate = expenseDate;
        this.category = category;
        this.status = "PENDING";
        this.createdAt = LocalDateTime.now();
    }

    // Getter ve Setter'lar
    public Long          getId()                      { return id; }
    public void          setId(Long v)                { this.id = v; }
    public Employee      getEmployee()                { return employee; }
    public void          setEmployee(Employee v)      { this.employee = v; }
    public String        getDescription()             { return description; }
    public void          setDescription(String v)     { this.description = v; }
    public double        getAmount()                  { return amount; }
    public void          setAmount(double v)          { this.amount = v; }
    public LocalDate     getExpenseDate()             { return expenseDate; }
    public void          setExpenseDate(LocalDate v)  { this.expenseDate = v; }
    public String        getCategory()                { return category; }
    public void          setCategory(String v)        { this.category = v; }
    public String        getStatus()                  { return status; }
    public void          setStatus(String v)          { this.status = v; }
    public String        getApproverNotes()           { return approverNotes; }
    public void          setApproverNotes(String v)   { this.approverNotes = v; }
    public LocalDateTime getCreatedAt()               { return createdAt; }
    public void          setCreatedAt(LocalDateTime v){ this.createdAt = v; }
    public LocalDateTime getUpdatedAt()               { return updatedAt; }
    public void          setUpdatedAt(LocalDateTime v){ this.updatedAt = v; }

    @Override
    public String toString() {
        return "[" + category + "] " + employee.getFullName() + " - $"
             + String.format("%.2f", amount) + " (" + status + ")";
    }
}


