package hrms.dao;

import hrms.db.DbInit;
import hrms.domain.Department;
import hrms.domain.Role;
import hrms.singleton.AppLogger;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/**
 * RoleDAO.java
 * package: hrms.dao
 * Week 6: DAO Layer + JDBC
 */
public class RoleDAO {

    private final AppLogger      logger  = AppLogger.getInstance();
    private final DepartmentDAO  deptDAO = new DepartmentDAO();

    public void save(Role role) throws SQLException {
        String sql = "INSERT INTO roles "
                   + "(title, department_id, base_salary_min, base_salary_max, "
                   + " job_description, is_active) VALUES (?, ?, ?, ?, ?, ?)";
        Connection conn = DbInit.getInstance().getConnection();
        PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
        ps.setString(1,     role.getTitle());
        ps.setLong(2,       role.getDepartment().getId());
        ps.setBigDecimal(3, role.getBaseSalaryMin());
        ps.setBigDecimal(4, role.getBaseSalaryMax());
        ps.setString(5,     role.getJobDescription());
        ps.setBoolean(6,    role.isActive());
        ps.executeUpdate();
        ResultSet rs = ps.getGeneratedKeys();
        if (rs.next()) role.setId(rs.getLong(1));
        rs.close(); ps.close();
        logger.logCreate(null, "roles", "Saved: " + role.getTitle());
    }

    public Role findById(Long id) throws SQLException {
        String sql = "SELECT * FROM roles WHERE id = ?";
        Connection conn = DbInit.getInstance().getConnection();
        PreparedStatement ps = conn.prepareStatement(sql);
        ps.setLong(1, id);
        ResultSet rs = ps.executeQuery();
        Role role = rs.next() ? mapRow(rs) : null;
        rs.close(); ps.close();
        return role;
    }

    public List<Role> findByDepartment(Long deptId) throws SQLException {
        String sql = "SELECT * FROM roles WHERE department_id = ? AND is_active = 1";
        Connection conn = DbInit.getInstance().getConnection();
        PreparedStatement ps = conn.prepareStatement(sql);
        ps.setLong(1, deptId);
        ResultSet rs = ps.executeQuery();
        List<Role> list = new ArrayList<>();
        while (rs.next()) list.add(mapRow(rs));
        rs.close(); ps.close();
        return list;
    }

    public List<Role> findAll() throws SQLException {
        String sql = "SELECT * FROM roles WHERE is_active = 1 ORDER BY title";
        Connection conn = DbInit.getInstance().getConnection();
        Statement st = conn.createStatement();
        ResultSet rs = st.executeQuery(sql);
        List<Role> list = new ArrayList<>();
        while (rs.next()) list.add(mapRow(rs));
        rs.close(); st.close();
        return list;
    }

    public Role findByTitleAndDepartment(String title, Long deptId) throws SQLException {
        String sql = "SELECT * FROM roles WHERE title = ? AND department_id = ? AND is_active = 1";
        Connection conn = DbInit.getInstance().getConnection();
        PreparedStatement ps = conn.prepareStatement(sql);
        ps.setString(1, title);
        ps.setLong(2, deptId);
        ResultSet rs = ps.executeQuery();
        Role role = rs.next() ? mapRow(rs) : null;
        rs.close(); ps.close();
        return role;
    }

    private Role mapRow(ResultSet rs) throws SQLException {
        Department dept = deptDAO.findById(rs.getLong("department_id"));
        Role role = new Role(
            rs.getString("title"), dept,
            rs.getBigDecimal("base_salary_min"),
            rs.getBigDecimal("base_salary_max"),
            rs.getString("job_description"));
        role.setId(rs.getLong("id"));
        role.setActive(rs.getBoolean("is_active"));
        return role;
    }
}
