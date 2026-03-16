package hrms.factory;

import hrms.domain.Attendance;
import hrms.domain.Employee;

import java.time.LocalDate;
import java.time.LocalTime;

/**
 * AttendanceFactory.java  —  Factory Pattern
 * package: hrms.factory
 * Week 4: Factory Pattern
 *
 * Centralizes attendance record creation.
 * Caller only provides: which employee (+ optional entry type).
 * work_date = today, status = PRESENT, check_in = now() are auto-set.
 */
public class AttendanceFactory {

    private AttendanceFactory() {}

    public static Attendance createRecord(Employee employee) {
        return new Attendance(employee, LocalDate.now(),
                LocalTime.now(), "OFFICE", "PRESENT");
    }

    public static Attendance createRemoteRecord(Employee employee) {
        Attendance a = createRecord(employee);
        a.setEntryType("REMOTE");
        return a;
    }

    public static Attendance createFieldRecord(Employee employee) {
        Attendance a = createRecord(employee);
        a.setEntryType("FIELD");
        return a;
    }

    public static Attendance createAbsenceRecord(Employee employee) {
        Attendance a = new Attendance();
        a.setEmployee(employee);
        a.setWorkDate(LocalDate.now());
        a.setStatus("ABSENT");
        a.setEntryType("OFFICE");
        return a;
    }

    public static Attendance createLateRecord(Employee employee) {
        Attendance a = createRecord(employee);
        a.setStatus("LATE");
        return a;
    }

    public static Attendance createOnLeaveRecord(Employee employee) {
        Attendance a = new Attendance();
        a.setEmployee(employee);
        a.setWorkDate(LocalDate.now());
        a.setStatus("ON_LEAVE");
        a.setEntryType("OFFICE");
        return a;
    }
}
