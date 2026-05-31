package hrms.service;

import hrms.dao.ShiftAssignmentDAO;
import hrms.dao.ShiftDAO;
import hrms.domain.Shift;
import hrms.domain.ShiftAssignment;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;


public class ShiftService {

    private final ShiftDAO shiftDAO = new ShiftDAO();
    private final ShiftAssignmentDAO shiftAssignmentDAO = new ShiftAssignmentDAO();

    public void saveShift(Shift shift) throws SQLException {
        if (shift.getName() == null || shift.getName().trim().isEmpty()) {
            throw new IllegalArgumentException("Shift name is required.");
        }
        if (shift.getStartTime() == null || shift.getEndTime() == null) {
            throw new IllegalArgumentException("Shift start and end times are required.");
        }
        if (shift.getStartTime().equals(shift.getEndTime())) {
            throw new IllegalArgumentException("Shift start and end times cannot be the same.");
        }
        if (shift.getId() == null) shiftDAO.save(shift);
        else shiftDAO.update(shift);
    }

    public List<Shift> getAllShifts() throws SQLException {
        return shiftDAO.findAll();
    }

    public List<Shift> getActiveShifts() throws SQLException {
        return shiftDAO.findAllActive();
    }

    public void assignShift(Long employeeId, Long shiftId, LocalDate effectiveFrom) throws SQLException {
        shiftAssignmentDAO.assignShift(employeeId, shiftId, effectiveFrom);
    }

    public ShiftAssignment getCurrentAssignment(Long employeeId, LocalDate onDate) throws SQLException {
        return shiftAssignmentDAO.findCurrentByEmployee(employeeId, onDate);
    }

    public ShiftAssignment getNextAssignment(Long employeeId, LocalDate afterDate) throws SQLException {
        return shiftAssignmentDAO.findNextByEmployee(employeeId, afterDate);
    }

    public String buildTodayAssignmentNotice(Long employeeId, LocalDate today) throws SQLException {
        ShiftAssignment assignment = shiftAssignmentDAO.findCurrentByEmployee(employeeId, today);
        if (assignment == null || assignment.getShift() == null || assignment.getEffectiveFrom() == null) {
            return null;
        }
        if (!today.equals(assignment.getEffectiveFrom())) {
            return null;
        }
        Shift shift = assignment.getShift();
        return "New shift assigned for today: " + shift.getName()
                + " (" + shift.getStartTime() + " - " + shift.getEndTime() + ")"
                + " | Work Type: " + shift.getWorkType();
    }

    public List<ShiftAssignment> getAssignmentsForEmployee(Long employeeId) throws SQLException {
        return shiftAssignmentDAO.findByEmployee(employeeId);
    }

    public List<ShiftAssignment> getAllActiveAssignments() throws SQLException {
        return shiftAssignmentDAO.findAllActiveAssignments();
    }

    public List<ShiftAssignment> getAllAssignments() throws SQLException {
        return shiftAssignmentDAO.findAllAssignments();
    }

    public void removeAssignment(Long assignmentId) throws SQLException {
        int affected = shiftAssignmentDAO.deleteAssignment(assignmentId);
        if (affected == 0) {
            throw new SQLException("Shift assignment not found (id=" + assignmentId + ").");
        }
    }
}


