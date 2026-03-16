package hrms.domain;

/**
 * LeaveBalance.java
 * package: hrms.domain
 * Maps to: leave_balances table
 *
 * Rows created automatically by trigger trg_after_employee_insert.
 * available_days is a STORED column — DB calculates, Java only reads.
 */
public class LeaveBalance {

    private Long     id;
    private Employee employee;
    private String   leaveType;
    private int      totalDays;
    private int      usedDays;
    private int      availableDays; // STORED — read only

    public LeaveBalance() {}

    public Long     getId()                 { return id; }
    public void     setId(Long v)           { this.id = v; }
    public Employee getEmployee()           { return employee; }
    public void     setEmployee(Employee v) { this.employee = v; }
    public String   getLeaveType()          { return leaveType; }
    public void     setLeaveType(String v)  { this.leaveType = v; }
    public int      getTotalDays()          { return totalDays; }
    public void     setTotalDays(int v)     { this.totalDays = v; }
    public int      getUsedDays()           { return usedDays; }
    public void     setUsedDays(int v)      { this.usedDays = v; }
    public int      getAvailableDays()      { return availableDays; }
    public void     setAvailableDays(int v) { this.availableDays = v; }

    @Override
    public String toString() {
        return leaveType + ": " + availableDays + "/" + totalDays + " days left";
    }
}
