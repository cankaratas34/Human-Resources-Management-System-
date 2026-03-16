package hrms.domain;

import java.time.LocalDate;
import java.time.LocalTime;

/**
 * Attendance.java
 * package: hrms.domain
 * Week 4: Factory Pattern — created via AttendanceFactory
 * Maps to: attendance table
 *
 * DB constraint: UNIQUE (employee_id, work_date)
 * DB constraint: check_out > check_in (or NULL)
 */
public class Attendance {

    private Long      id;
    private Employee  employee;
    private LocalDate workDate;
    private LocalTime checkIn;
    private LocalTime checkOut;
    private String    entryType; // OFFICE | REMOTE | FIELD
    private String    status;    // PRESENT | ABSENT | LATE | ON_LEAVE | HOLIDAY

    public Attendance() {}

    public Attendance(Employee employee, LocalDate workDate,
                      LocalTime checkIn, String entryType, String status) {
        this.employee  = employee;
        this.workDate  = workDate;
        this.checkIn   = checkIn;
        this.entryType = entryType;
        this.status    = status;
    }

    public Long      getId()                    { return id; }
    public void      setId(Long v)              { this.id = v; }
    public Employee  getEmployee()              { return employee; }
    public void      setEmployee(Employee v)    { this.employee = v; }
    public LocalDate getWorkDate()              { return workDate; }
    public void      setWorkDate(LocalDate v)   { this.workDate = v; }
    public LocalTime getCheckIn()               { return checkIn; }
    public void      setCheckIn(LocalTime v)    { this.checkIn = v; }
    public LocalTime getCheckOut()              { return checkOut; }
    public void      setCheckOut(LocalTime v) {
        if (v != null && checkIn != null && v.isBefore(checkIn))
            throw new IllegalArgumentException("Check-out cannot be before check-in");
        this.checkOut = v;
    }
    public String    getEntryType()             { return entryType; }
    public void      setEntryType(String v)     { this.entryType = v; }
    public String    getStatus()                { return status; }
    public void      setStatus(String v)        { this.status = v; }

    @Override
    public String toString() {
        return employee.getFullName() + " | " + workDate
             + " | " + status + " | " + entryType;
    }
}
