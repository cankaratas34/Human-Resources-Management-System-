package hrms.dao;

import hrms.db.DbInit;
import hrms.domain.Department;
import hrms.domain.Employee;
import hrms.singleton.AppLogger;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/**
 * DepartmentDAO.java
 * package: hrms.dao
 * Week 6: DAO Layer + JDBC
 */
public class DepartmentDAO {

    private final AppLogger logger = AppLogger.getInstance();

    public void save(Department dept) throws SQLException {
        String sql = "INSERT INTO departments (name, location, budget_code, is_active) "
                   + "VALUES (?, ?, ?, ?)";
        Connection conn = DbInit.getInstance().getConnection();
        PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
        ps.setString(1, dept.getName());
        ps.setString(2, dept.getLocation());
        ps.setString(3, dept.getBudgetCode());
        ps.setBoolean(4, dept.isActive());
        ps.executeUpdate();
        ResultSet rs = ps.getGeneratedKeys();
        if (rs.next()) dept.setId(rs.getLong(1));
        rs.close(); ps.close();
        logger.logCreate(null, "departments", "Saved: " + dept.getName());
    }

    public void updateManager(Department dept) throws SQLException {
        String sql = "UPDATE departments SET manager_id = ? WHERE id = ?";
        Connection conn = DbInit.getInstance().getConnection();
        PreparedStatement ps = conn.prepareStatement(sql);
        if (dept.getManager() != null) ps.setLong(1, dept.getManager().getId());
        else                           ps.setNull(1, Types.BIGINT);
        ps.setLong(2, dept.getId());
        ps.executeUpdate(); ps.close();
    }

    public Department findById(Long id) throws SQLException {
        String sql = "SELECT * FROM departments WHERE id = ?";
        Connection conn = DbInit.getInstance().getConnection();
        PreparedStatement ps = conn.prepareStatement(sql);
        ps.setLong(1, id);
        ResultSet rs = ps.executeQuery();
        Department d = rs.next() ? mapRow(rs) : null;
        rs.close(); ps.close();
        return d;
    }

    public List<Department> findAllActive() throws SQLException {
        String sql = "SELECT * FROM departments WHERE is_active = 1 ORDER BY name";
        Connection conn = DbInit.getInstance().getConnection();
        Statement st = conn.createStatement();
        ResultSet rs = st.executeQuery(sql);
        List<Department> list = new ArrayList<>();
        while (rs.next()) list.add(mapRow(rs));
        rs.close(); st.close();
        return list;
    }

    public void softDelete(Long id, Long actorId) throws SQLException {
        String sql = "UPDATE departments SET is_active = 0 WHERE id = ?";
        Connection conn = DbInit.getInstance().getConnection();
        PreparedStatement ps = conn.prepareStatement(sql);
        ps.setLong(1, id); ps.executeUpdate(); ps.close();
        logger.logDelete(actorId, "departments", "Soft-deleted id=" + id);
    }

    private Department mapRow(ResultSet rs) throws SQLException {
        Department d = new Department(
            rs.getString("name"), rs.getString("location"), rs.getString("budget_code"));
        d.setId(rs.getLong("id"));
        d.setActive(rs.getBoolean("is_active"));
        return d;
    }
}
