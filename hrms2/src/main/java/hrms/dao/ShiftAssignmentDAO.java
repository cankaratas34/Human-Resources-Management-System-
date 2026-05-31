package hrms.dao;

import hrms.db.DbInit;
import hrms.domain.ShiftAssignment;

import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class ShiftAssignmentDAO {

    private final EmployeeDAO employeeDAO = new EmployeeDAO();
    private final ShiftDAO shiftDAO = new ShiftDAO();

    public void assignShift(Long employeeId, Long shiftId, LocalDate effectiveFrom) throws SQLException {
        Connection conn = DbInit.getInstance().getConnection();

        String deleteFuture = "DELETE FROM employee_shifts WHERE employee_id = ? AND effective_from >= ?";
        PreparedStatement deletePs = conn.prepareStatement(deleteFuture);
        deletePs.setLong(1, employeeId);
        deletePs.setDate(2, Date.valueOf(effectiveFrom));
        deletePs.executeUpdate();
        deletePs.close();

        String closeExisting = "UPDATE employee_shifts "
                + "SET is_active = 0, effective_to = DATEADD(DAY, -1, ?) "
                + "WHERE employee_id = ? AND is_active = 1 "
                + "AND effective_from < ? "
                + "AND (effective_to IS NULL OR effective_to >= ?)";
        PreparedStatement closePs = conn.prepareStatement(closeExisting);
        closePs.setDate(1, Date.valueOf(effectiveFrom));
        closePs.setLong(2, employeeId);
        closePs.setDate(3, Date.valueOf(effectiveFrom));
        closePs.setDate(4, Date.valueOf(effectiveFrom));
        closePs.executeUpdate();
        closePs.close();

        String insertSql = "INSERT INTO employee_shifts "
                + "(employee_id, shift_id, effective_from, effective_to, is_active) VALUES (?,?,?,?,?)";
        PreparedStatement insertPs = conn.prepareStatement(insertSql);
        insertPs.setLong(1, employeeId);
        insertPs.setLong(2, shiftId);
        insertPs.setDate(3, Date.valueOf(effectiveFrom));
        insertPs.setNull(4, Types.DATE);
        insertPs.setBoolean(5, true);
        insertPs.executeUpdate();
        insertPs.close();
    }

    public ShiftAssignment findCurrentByEmployee(Long employeeId, LocalDate onDate) throws SQLException {
        String sql = "SELECT TOP 1 * FROM employee_shifts "
                + "WHERE employee_id = ? AND is_active = 1 AND effective_from <= ? "
                + "AND (effective_to IS NULL OR effective_to >= ?) "
                + "ORDER BY effective_from DESC, id DESC";
        Connection conn = DbInit.getInstance().getConnection();
        PreparedStatement ps = conn.prepareStatement(sql);
        ps.setLong(1, employeeId);
        ps.setDate(2, Date.valueOf(onDate));
        ps.setDate(3, Date.valueOf(onDate));
        ResultSet rs = ps.executeQuery();
        ShiftAssignment assignment = rs.next() ? mapRow(rs) : null;
        rs.close();
        ps.close();
        return assignment;
    }

    public ShiftAssignment findNextByEmployee(Long employeeId, LocalDate afterDate) throws SQLException {
        String sql = "SELECT TOP 1 * FROM employee_shifts "
                + "WHERE employee_id = ? AND is_active = 1 AND effective_from > ? "
                + "ORDER BY effective_from ASC, id ASC";
        Connection conn = DbInit.getInstance().getConnection();
        PreparedStatement ps = conn.prepareStatement(sql);
        ps.setLong(1, employeeId);
        ps.setDate(2, Date.valueOf(afterDate));
        ResultSet rs = ps.executeQuery();
        ShiftAssignment assignment = rs.next() ? mapRow(rs) : null;
        rs.close();
        ps.close();
        return assignment;
    }

    public List<ShiftAssignment> findByEmployee(Long employeeId) throws SQLException {
        String sql = "SELECT * FROM employee_shifts WHERE employee_id = ? ORDER BY is_active DESC, effective_from DESC, id DESC";
        Connection conn = DbInit.getInstance().getConnection();
        PreparedStatement ps = conn.prepareStatement(sql);
        ps.setLong(1, employeeId);
        ResultSet rs = ps.executeQuery();
        List<ShiftAssignment> list = new ArrayList<>();
        while (rs.next()) list.add(mapRow(rs));
        rs.close();
        ps.close();
        return list;
    }

    public List<ShiftAssignment> findAllActiveAssignments() throws SQLException {
        String sql = "SELECT * FROM employee_shifts WHERE is_active = 1 ORDER BY effective_from DESC, id DESC";
        Connection conn = DbInit.getInstance().getConnection();
        PreparedStatement ps = conn.prepareStatement(sql);
        ResultSet rs = ps.executeQuery();
        List<ShiftAssignment> list = new ArrayList<>();
        while (rs.next()) list.add(mapRow(rs));
        rs.close();
        ps.close();
        return list;
    }

    public List<ShiftAssignment> findAllAssignments() throws SQLException {
        String sql = "SELECT * FROM employee_shifts ORDER BY employee_id ASC, effective_from DESC, id DESC";
        Connection conn = DbInit.getInstance().getConnection();
        PreparedStatement ps = conn.prepareStatement(sql);
        ResultSet rs = ps.executeQuery();
        List<ShiftAssignment> list = new ArrayList<>();
        while (rs.next()) list.add(mapRow(rs));
        rs.close();
        ps.close();
        return list;
    }

    public int deleteAssignment(Long assignmentId) throws SQLException {
        String sql = "DELETE FROM employee_shifts WHERE id = ?";
        Connection conn = DbInit.getInstance().getConnection();
        PreparedStatement ps = conn.prepareStatement(sql);
        ps.setLong(1, assignmentId);
        int affected = ps.executeUpdate();
        ps.close();
        return affected;
    }

    private ShiftAssignment mapRow(ResultSet rs) throws SQLException {
        ShiftAssignment assignment = new ShiftAssignment();
        assignment.setId(rs.getLong("id"));
        assignment.setEmployee(employeeDAO.findById(rs.getLong("employee_id")));
        assignment.setShift(shiftDAO.findById(rs.getLong("shift_id")));
        assignment.setEffectiveFrom(rs.getDate("effective_from").toLocalDate());
        Date effectiveTo = rs.getDate("effective_to");
        if (effectiveTo != null) assignment.setEffectiveTo(effectiveTo.toLocalDate());
        assignment.setActive(rs.getBoolean("is_active"));
        return assignment;
    }
}


