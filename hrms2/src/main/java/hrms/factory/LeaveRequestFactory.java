package hrms.factory;

import hrms.domain.Employee;
import hrms.domain.LeaveRequest;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

/**
 * LeaveRequestFactory.java  —  Factory Pattern
 * package: hrms.factory
 * Week 4: Factory Pattern
 *
 * status = PENDING, createdAt = now(), approvedBy = null are auto-set.
 */
public class LeaveRequestFactory {

    private LeaveRequestFactory() {}

    private static final String[] VALID_TYPES = {
        "ANNUAL_LEAVE", "SICK_LEAVE", "CASUAL_LEAVE", "PRIVILEGE_LEAVE"
    };

    public static LeaveRequest create(Employee employee, String leaveType,
                                      LocalDate start, LocalDate end, String reason) {
        validateDates(start, end);
        validateType(leaveType);

        LeaveRequest req = new LeaveRequest();
        req.setEmployee(employee);
        req.setLeaveType(leaveType.toUpperCase());
        req.setStartDate(start);
        req.setEndDate(end);
        req.setReason(reason);
        req.setStatus("PENDING");
        req.setCreatedAt(LocalDateTime.now());
        req.setTotalDays((int) ChronoUnit.DAYS.between(start, end) + 1);
        return req;
    }

    public static LeaveRequest createSickLeave(Employee employee, String reason) {
        return create(employee, "SICK_LEAVE", LocalDate.now(), LocalDate.now(), reason);
    }

    public static LeaveRequest createAnnualLeave(Employee employee,
                                                  LocalDate start, LocalDate end,
                                                  String reason) {
        return create(employee, "ANNUAL_LEAVE", start, end, reason);
    }

    public static LeaveRequest createCasualLeave(Employee employee,
                                                  LocalDate start, LocalDate end,
                                                  String reason) {
        return create(employee, "CASUAL_LEAVE", start, end, reason);
    }

    private static void validateDates(LocalDate start, LocalDate end) {
        if (end.isBefore(start))
            throw new IllegalArgumentException(
                "End date cannot be before start date. Start: " + start + " End: " + end);
    }

    private static void validateType(String type) {
        for (String t : VALID_TYPES) if (t.equals(type.toUpperCase())) return;
        throw new IllegalArgumentException(
            "Invalid leave type: " + type
            + ". Valid: ANNUAL_LEAVE | SICK_LEAVE | CASUAL_LEAVE | PRIVILEGE_LEAVE");
    }
}
