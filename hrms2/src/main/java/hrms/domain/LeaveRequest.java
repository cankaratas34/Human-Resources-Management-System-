package hrms.domain;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

/**
 * LeaveRequest.java
 * package: hrms.domain
 * Week 4: Factory Pattern — created via LeaveRequestFactory
 * Maps to: leave_requests table
 *
 * STORED column: total_days = DATEDIFF(end, start) + 1 (DB calculates)
 * Status flow: PENDING -> APPROVED / REJECTED / CANCELLED
 */
public class LeaveRequest {

    private Long          id;
    private Employee      employee;
    private String        leaveType;   // ANNUAL_LEAVE|SICK_LEAVE|CASUAL_LEAVE|PRIVILEGE_LEAVE
    private LocalDate     startDate;
    private LocalDate     endDate;
    private int           totalDays;   // STORED — DB authoritative, set locally for display
    private String        reason;
    private String        status;      // PENDING|APPROVED|REJECTED|CANCELLED
    private Employee      approvedBy;
    private LocalDateTime createdAt;

    public LeaveRequest() {}

    public LeaveRequest(Employee employee, String leaveType,
                        LocalDate start, LocalDate end, String reason) {
        this.employee  = employee;
        this.leaveType = leaveType;
        this.startDate = start;
        this.endDate   = end;
        this.reason    = reason;
        this.status    = "PENDING";
        this.createdAt = LocalDateTime.now();
        this.totalDays = (int) ChronoUnit.DAYS.between(start, end) + 1;
    }

    public Long          getId()                       { return id; }
    public void          setId(Long v)                 { this.id = v; }
    public Employee      getEmployee()                 { return employee; }
    public void          setEmployee(Employee v)       { this.employee = v; }
    public String        getLeaveType()                { return leaveType; }
    public void          setLeaveType(String v)        { this.leaveType = v; }
    public LocalDate     getStartDate()                { return startDate; }
    public void          setStartDate(LocalDate v)     { this.startDate = v; }
    public LocalDate     getEndDate()                  { return endDate; }
    public void          setEndDate(LocalDate v)       { this.endDate = v; }
    public int           getTotalDays()                { return totalDays; }
    public void          setTotalDays(int v)           { this.totalDays = v; }
    public String        getReason()                   { return reason; }
    public void          setReason(String v)           { this.reason = v; }
    public String        getStatus()                   { return status; }
    public void          setStatus(String v)           { this.status = v; }
    public Employee      getApprovedBy()               { return approvedBy; }
    public void          setApprovedBy(Employee v)     { this.approvedBy = v; }
    public LocalDateTime getCreatedAt()                { return createdAt; }
    public void          setCreatedAt(LocalDateTime v) { this.createdAt = v; }

    @Override
    public String toString() {
        return employee.getFullName() + " | " + leaveType
             + " | " + startDate + " - " + endDate
             + " (" + totalDays + " days) | " + status;
    }
}
