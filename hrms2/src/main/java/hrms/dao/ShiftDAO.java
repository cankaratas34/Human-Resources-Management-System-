package hrms.dao;

import hrms.db.DbInit;
import hrms.domain.Shift;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class ShiftDAO {

    public void save(Shift shift) throws SQLException {
        String sql = "INSERT INTO shifts "
                + "(name, start_time, end_time, break_minutes, grace_minutes, work_type, is_active) "
                + "VALUES (?,?,?,?,?,?,?)";
        Connection conn = DbInit.getInstance().getConnection();
        PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
        ps.setString(1, shift.getName());
        ps.setTime(2, Time.valueOf(shift.getStartTime()));
        ps.setTime(3, Time.valueOf(shift.getEndTime()));
        ps.setInt(4, shift.getBreakMinutes());
        ps.setInt(5, shift.getGraceMinutes());
        ps.setString(6, shift.getWorkType().toUpperCase());
        ps.setBoolean(7, shift.isActive());
        ps.executeUpdate();
        ResultSet rs = ps.getGeneratedKeys();
        if (rs.next()) shift.setId(rs.getLong(1));
        rs.close();
        ps.close();
    }

    public void update(Shift shift) throws SQLException {
        String sql = "UPDATE shifts SET name = ?, start_time = ?, end_time = ?, break_minutes = ?, "
                + "grace_minutes = ?, work_type = ?, is_active = ? WHERE id = ?";
        Connection conn = DbInit.getInstance().getConnection();
        PreparedStatement ps = conn.prepareStatement(sql);
        ps.setString(1, shift.getName());
        ps.setTime(2, Time.valueOf(shift.getStartTime()));
        ps.setTime(3, Time.valueOf(shift.getEndTime()));
        ps.setInt(4, shift.getBreakMinutes());
        ps.setInt(5, shift.getGraceMinutes());
        ps.setString(6, shift.getWorkType().toUpperCase());
        ps.setBoolean(7, shift.isActive());
        ps.setLong(8, shift.getId());
        ps.executeUpdate();
        ps.close();
    }

    public Shift findById(Long id) throws SQLException {
        String sql = "SELECT * FROM shifts WHERE id = ?";
        Connection conn = DbInit.getInstance().getConnection();
        PreparedStatement ps = conn.prepareStatement(sql);
        ps.setLong(1, id);
        ResultSet rs = ps.executeQuery();
        Shift shift = rs.next() ? mapRow(rs) : null;
        rs.close();
        ps.close();
        return shift;
    }

    public List<Shift> findAll() throws SQLException {
        String sql = "SELECT * FROM shifts ORDER BY is_active DESC, start_time ASC, name ASC";
        Connection conn = DbInit.getInstance().getConnection();
        PreparedStatement ps = conn.prepareStatement(sql);
        ResultSet rs = ps.executeQuery();
        List<Shift> list = new ArrayList<>();
        while (rs.next()) list.add(mapRow(rs));
        rs.close();
        ps.close();
        return list;
    }

    public List<Shift> findAllActive() throws SQLException {
        String sql = "SELECT * FROM shifts WHERE is_active = 1 ORDER BY start_time ASC, name ASC";
        Connection conn = DbInit.getInstance().getConnection();
        PreparedStatement ps = conn.prepareStatement(sql);
        ResultSet rs = ps.executeQuery();
        List<Shift> list = new ArrayList<>();
        while (rs.next()) list.add(mapRow(rs));
        rs.close();
        ps.close();
        return list;
    }

    private Shift mapRow(ResultSet rs) throws SQLException {
        Shift shift = new Shift();
        shift.setId(rs.getLong("id"));
        shift.setName(rs.getString("name"));
        shift.setStartTime(rs.getTime("start_time").toLocalTime());
        shift.setEndTime(rs.getTime("end_time").toLocalTime());
        shift.setBreakMinutes(rs.getInt("break_minutes"));
        shift.setGraceMinutes(rs.getInt("grace_minutes"));
        shift.setWorkType(rs.getString("work_type"));
        shift.setActive(rs.getBoolean("is_active"));
        return shift;
    }
}

