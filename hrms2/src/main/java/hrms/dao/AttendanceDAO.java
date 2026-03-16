package hrms.dao;

import hrms.db.DbInit;
import hrms.domain.Attendance;
import hrms.domain.Employee;
import hrms.singleton.AppLogger;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/**
 * AttendanceDAO.java
 * package: hrms.dao
 */
public class AttendanceDAO {

    private final EmployeeDAO empDAO = new EmployeeDAO();

    public void save(Attendance att) throws SQLException {
        String sql = "INSERT INTO attendance "
                   + "(employee_id, work_date, check_in, check_out, entry_type, status) "
                   + "VALUES (?,?,?,?,?,?)";
        Connection conn = DbInit.getInstance().getConnection();
        PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
        ps.setLong(1,   att.getEmployee().getId());
        ps.setDate(2,   Date.valueOf(att.getWorkDate()));
        if (att.getCheckIn()  != null) ps.setTime(3, Time.valueOf(att.getCheckIn()));
        else                           ps.setNull(3, Types.TIME);
        if (att.getCheckOut() != null) ps.setTime(4, Time.valueOf(att.getCheckOut()));
        else                           ps.setNull(4, Types.TIME);
        ps.setString(5, att.getEntryType().toUpperCase());
        ps.setString(6, att.getStatus().toUpperCase());
        ps.executeUpdate();
        ResultSet rs = ps.getGeneratedKeys();
        if (rs.next()) att.setId(rs.getLong(1));
        rs.close(); ps.close();
    }

    public void updateCheckOut(Attendance att) throws SQLException {
        String sql = "UPDATE attendance SET check_out = ?, status = ? WHERE id = ?";
        Connection conn = DbInit.getInstance().getConnection();
        PreparedStatement ps = conn.prepareStatement(sql);
        if (att.getCheckOut() != null) ps.setTime(1, Time.valueOf(att.getCheckOut()));
        else                           ps.setNull(1, Types.TIME);
        ps.setString(2, att.getStatus().toUpperCase());
        ps.setLong(3, att.getId());
        ps.executeUpdate(); ps.close();
    }

    public Attendance findTodayByEmployee(Long empId) throws SQLException {
        String sql = "SELECT * FROM attendance WHERE employee_id = ? AND work_date = CURDATE()";
        Connection conn = DbInit.getInstance().getConnection();
        PreparedStatement ps = conn.prepareStatement(sql);
        ps.setLong(1, empId);
        ResultSet rs = ps.executeQuery();
        Attendance att = rs.next() ? mapRow(rs) : null;
        rs.close(); ps.close();
        return att;
    }

    public List<Attendance> findByEmployee(Long empId) throws SQLException {
        String sql = "SELECT * FROM attendance WHERE employee_id = ? ORDER BY work_date DESC";
        Connection conn = DbInit.getInstance().getConnection();
        PreparedStatement ps = conn.prepareStatement(sql);
        ps.setLong(1, empId);
        ResultSet rs = ps.executeQuery();
        List<Attendance> list = new ArrayList<>();
        while (rs.next()) list.add(mapRow(rs));
        rs.close(); ps.close();
        return list;
    }

    private Attendance mapRow(ResultSet rs) throws SQLException {
        Attendance att = new Attendance();
        att.setId(rs.getLong("id"));
        att.setWorkDate(rs.getDate("work_date").toLocalDate());
        att.setEntryType(rs.getString("entry_type"));
        att.setStatus(rs.getString("status"));
        Time ci = rs.getTime("check_in"),  co = rs.getTime("check_out");
        if (ci != null) att.setCheckIn(ci.toLocalTime());
        if (co != null) att.setCheckOut(co.toLocalTime());
        att.setEmployee(empDAO.findById(rs.getLong("employee_id")));
        return att;
    }
}
