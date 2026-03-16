package hrms.domain;

/**
 * Manager.java  —  extends Employee
 * package: hrms.domain
 * Week 2: Polymorphism
 */
public class Manager extends Employee {

    public Manager(Employee.Builder b) { super(b); }

    @Override
    public String getInfo() {
        return "[MANAGER] " + getFullName()
             + " | " + getRole().getTitle()
             + " | " + getDepartment().getName();
    }

    public void approveLeave(LeaveRequest req) {
        req.setStatus("APPROVED");
        req.setApprovedBy(this);
    }

    public void rejectLeave(LeaveRequest req) {
        req.setStatus("REJECTED");
        req.setApprovedBy(this);
    }

    public static class Builder extends Employee.Builder {
        public Builder(String nationalId, String email) {
            super(nationalId, email);
            this.systemRole("MANAGER");
        }
    }
}
