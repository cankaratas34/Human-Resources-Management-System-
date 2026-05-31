package hrms.service;

import hrms.dao.AttendanceDAO;
import hrms.dao.ShiftAssignmentDAO;
import hrms.domain.Attendance;
import hrms.domain.Employee;
import hrms.domain.ShiftAssignment;

import java.sql.SQLException;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;


public class AttendanceService {

    private final AttendanceDAO attendanceDAO = new AttendanceDAO();
    private final ShiftAssignmentDAO shiftAssignmentDAO = new ShiftAssignmentDAO();

    public Attendance checkIn(Employee employee, String entryType) throws SQLException {
        LocalDate today = LocalDate.now();
        Attendance existing = attendanceDAO.findByEmployeeAndDate(employee.getId(), today);
        if (existing != null) {
            String checkInText = existing.getCheckIn() == null ? "-" : existing.getCheckIn().toString();
            String checkOutText = existing.getCheckOut() == null ? "-" : existing.getCheckOut().toString();
            throw new IllegalStateException("This employee already has attendance for today (in: "
                    + checkInText + ", out: " + checkOutText + ").");
        }

        ShiftAssignment assignment = shiftAssignmentDAO.findCurrentByEmployee(employee.getId(), today);
        String resolvedEntryType = normalizeEntryType(entryType);
        String status = "PRESENT";
        LocalTime now = LocalTime.now().withSecond(0).withNano(0);

        if (assignment != null && assignment.getShift() != null) {
            if (entryType == null || entryType.trim().isEmpty()) {
                resolvedEntryType = assignment.getShift().getWorkType();
            }
            LocalTime lateThreshold = assignment.getShift().getStartTime()
                    .plusMinutes(assignment.getShift().getGraceMinutes());
            if (now.isAfter(lateThreshold)) {
                status = "LATE";
            }
        }

        Attendance attendance = new Attendance(employee, today, now, resolvedEntryType, status);
        attendanceDAO.save(attendance);
        return attendance;
    }

    public Attendance checkOut(Employee employee) throws SQLException {
        Attendance attendance = attendanceDAO.findByEmployeeAndDate(employee.getId(), LocalDate.now());
        if (attendance == null) {
            throw new IllegalStateException("No check-in found for today.");
        }
        if (attendance.getCheckOut() != null) {
            throw new IllegalStateException("This employee has already checked out today.");
        }

        attendance.setCheckOut(LocalTime.now().withSecond(0).withNano(0));
        attendanceDAO.updateCheckOut(attendance);
        return attendance;
    }

    public Attendance getTodayAttendance(Long employeeId) throws SQLException {
        return attendanceDAO.findTodayByEmployee(employeeId);
    }

    public List<Attendance> getEmployeeAttendance(Long employeeId) throws SQLException {
        return attendanceDAO.findByEmployee(employeeId);
    }

    public List<Attendance> getRecentAttendance() throws SQLException {
        return attendanceDAO.findAllRecent();
    }

    public int clearAttendanceForDate(Long employeeId, LocalDate date) throws SQLException {
        return attendanceDAO.deleteByEmployeeAndDate(employeeId, date);
    }

    public ShiftAssignment getShiftForDate(Long employeeId, LocalDate date) throws SQLException {
        return shiftAssignmentDAO.findCurrentByEmployee(employeeId, date);
    }

    public String calculateWorkedHours(Attendance attendance) {
        if (attendance == null || attendance.getCheckIn() == null || attendance.getCheckOut() == null) {
            return "-";
        }
        Duration duration = Duration.between(attendance.getCheckIn(), attendance.getCheckOut());
        long totalMinutes = duration.toMinutes();
        long hours = totalMinutes / 60;
        long minutes = totalMinutes % 60;
        return String.format("%02d:%02d", hours, minutes);
    }

    private String normalizeEntryType(String entryType) {
        if (entryType == null || entryType.trim().isEmpty()) {
            return "OFFICE";
        }
        return entryType.trim().toUpperCase();
    }
}

