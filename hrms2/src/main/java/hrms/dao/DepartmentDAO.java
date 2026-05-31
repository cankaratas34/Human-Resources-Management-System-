package hrms.dao;

import hrms.db.DbInit;
import hrms.domain.Department;
import hrms.domain.Employee;
import hrms.domain.Role;
import hrms.singleton.AppLogger;

import java.math.BigDecimal;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;


public class DepartmentDAO {

    private final AppLogger logger = AppLogger.getInstance();

    public void save(Department dept) throws SQLException {
        Connection conn = DbInit.getInstance().getConnection();
        try {
            String sql = "INSERT INTO departments (name, location, budget_code, work_type, is_active) "
                       + "VALUES (?, ?, ?, ?, ?)";
            PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
            ps.setString(1, dept.getName());
            ps.setString(2, dept.getLocation());
            ps.setString(3, dept.getBudgetCode());
            ps.setString(4, dept.getWorkType().name());
            ps.setBoolean(5, dept.isActive());
            ps.executeUpdate();
            ResultSet rs = ps.getGeneratedKeys();
            if (rs.next()) dept.setId(rs.getLong(1));
            rs.close();
            ps.close();
        } catch (SQLException ex) {
            // Eski DB semasi icin yedek yol (work_type kolonu yok)
            if (isInvalidColumnError(ex, "work_type")) {
                String fallbackSql = "INSERT INTO departments (name, location, budget_code, is_active) "
                                   + "VALUES (?, ?, ?, ?)";
                PreparedStatement ps = conn.prepareStatement(fallbackSql, Statement.RETURN_GENERATED_KEYS);
                ps.setString(1, dept.getName());
                ps.setString(2, dept.getLocation());
                ps.setString(3, dept.getBudgetCode());
                ps.setBoolean(4, dept.isActive());
                ps.executeUpdate();
                ResultSet rs = ps.getGeneratedKeys();
                if (rs.next()) dept.setId(rs.getLong(1));
                rs.close();
                ps.close();
            } else {
                throw ex;
            }
        }
        logger.logCreate(null, "departments", "Saved: " + dept.getName());
    }

    public void updateManager(Department dept) throws SQLException {
        String sql = "UPDATE departments SET manager_id = ? WHERE id = ?";
        Connection conn = DbInit.getInstance().getConnection();
        PreparedStatement ps = conn.prepareStatement(sql);
        if (dept.getManager() != null) ps.setLong(1, dept.getManager().getId());
        else                           ps.setNull(1, Types.BIGINT);
        ps.setLong(2, dept.getId());
        int updated = ps.executeUpdate();
        ps.close();
        if (updated == 0) throw new SQLException("Department manager update failed for id=" + dept.getId());
    }

    public void updateDepartment(Department dept) throws SQLException {
        Connection conn = DbInit.getInstance().getConnection();
        int updated;
        try {
            String sql = "UPDATE departments SET name = ?, location = ?, budget_code = ?, work_type = ? WHERE id = ?";
            PreparedStatement ps = conn.prepareStatement(sql);
            ps.setString(1, dept.getName());
            ps.setString(2, dept.getLocation());
            ps.setString(3, dept.getBudgetCode());
            ps.setString(4, dept.getWorkType().name());
            ps.setLong(5, dept.getId());
            updated = ps.executeUpdate();
            ps.close();
        } catch (SQLException ex) {
            // Eski DB semasi icin yedek yol (work_type kolonu yok)
            if (isInvalidColumnError(ex, "work_type")) {
                String fallbackSql = "UPDATE departments SET name = ?, location = ?, budget_code = ? WHERE id = ?";
                PreparedStatement ps = conn.prepareStatement(fallbackSql);
                ps.setString(1, dept.getName());
                ps.setString(2, dept.getLocation());
                ps.setString(3, dept.getBudgetCode());
                ps.setLong(4, dept.getId());
                updated = ps.executeUpdate();
                ps.close();
            } else {
                throw ex;
            }
        }
        if (updated == 0) throw new SQLException("Department update failed for id=" + dept.getId());
    }

    public Department findById(Long id) throws SQLException {
        String sql = "SELECT d.*, e.first_name, e.last_name FROM departments d " +
                     "LEFT JOIN employees e ON d.manager_id = e.id WHERE d.id = ?";
        Connection conn = DbInit.getInstance().getConnection();
        PreparedStatement ps = conn.prepareStatement(sql);
        ps.setLong(1, id);
        ResultSet rs = ps.executeQuery();
        Department d = rs.next() ? mapRow(rs) : null;
        rs.close(); ps.close();
        return d;
    }

    public List<Department> findAllActive() throws SQLException {
        String sql = "SELECT d.*, e.first_name, e.last_name FROM departments d " +
                     "LEFT JOIN employees e ON d.manager_id = e.id " +
                     "WHERE d.is_active = 1 ORDER BY d.name";
        Connection conn = DbInit.getInstance().getConnection();
        PreparedStatement ps = conn.prepareStatement(sql);
        ResultSet rs = ps.executeQuery();
        List<Department> list = new ArrayList<>();
        while (rs.next()) list.add(mapRow(rs));
        rs.close(); ps.close();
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

        // work_type varsa DB'den al (eski semada yoksa HYBRID'e dus)
        try {
            String wt = rs.getString("work_type");
            if (wt != null && !wt.isBlank()) d.setWorkType(Department.WorkType.valueOf(wt));
        } catch (Exception ignored) {
            d.setWorkType(Department.WorkType.HYBRID);
        }

        String firstName = rs.getString("first_name");
        String lastName = rs.getString("last_name");
        long managerId = rs.getLong("manager_id");
        if (firstName != null && lastName != null && !rs.wasNull()) {
            Role placeholderRole = new Role("Manager", d, BigDecimal.ZERO, BigDecimal.ZERO, "Manager");
            Employee placeholder = new Employee.Builder("00000000000", "mgr@placeholder.com")
                .id(managerId)
                .firstName(firstName)
                .lastName(lastName)
                .department(d)
                .role(placeholderRole)
                .username("mgr" + managerId)
                .passwordHash("")
                .build();
            d.setManager(placeholder);
        }
        return d;
    }

    private boolean isInvalidColumnError(SQLException ex, String columnName) {
        SQLException cur = ex;
        while (cur != null) {
            // SQL Server: 207 = Gecersiz sutun adi
            if (cur.getErrorCode() == 207) return true;

            String msg = cur.getMessage();
            if (msg != null) {
                String lower = msg.toLowerCase();
                String col = columnName == null ? "" : columnName.toLowerCase();
                boolean mentionsInvalidColumn =
                        lower.contains("invalid column name")
                        || lower.contains("gecersiz sutun adi")
                        || lower.contains("geçersiz sütun adı");
                if (mentionsInvalidColumn && (col.isEmpty() || lower.contains(col))) {
                    return true;
                }
            }

            cur = cur.getNextException();
        }
        return false;
    }
}
