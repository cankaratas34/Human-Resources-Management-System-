package hrms.dao;

import hrms.db.DbInit;
import hrms.domain.Department;
import hrms.domain.Employee;
import hrms.domain.Project;
import hrms.singleton.AppLogger;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/**
 * ProjectDAO.java
 * package: hrms.dao
 * Handles both projects and employee_projects (N:M bridge) tables.
 */
public class ProjectDAO {

    private final AppLogger     logger  = AppLogger.getInstance();
    private final DepartmentDAO deptDAO = new DepartmentDAO();
    private final EmployeeDAO   empDAO  = new EmployeeDAO();

    public void save(Project p) throws SQLException {
        String sql = "INSERT INTO projects "
                   + "(title, description, start_date, deadline, budget, "
                   + " department_id, status, is_active) VALUES (?,?,?,?,?,?,?,?)";
        Connection conn = DbInit.getInstance().getConnection();
        PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
        ps.setString(1,     p.getTitle());
        ps.setString(2,     p.getDescription());
        ps.setDate(3,       Date.valueOf(p.getStartDate()));
        ps.setDate(4,       Date.valueOf(p.getDeadline()));
        ps.setBigDecimal(5, p.getBudget());
        ps.setLong(6,       p.getDepartment().getId());
        ps.setString(7,     p.getStatus().toUpperCase());
        ps.setBoolean(8,    p.isActive());
        ps.executeUpdate();
        ResultSet rs = ps.getGeneratedKeys();
        if (rs.next()) p.setId(rs.getLong(1));
        rs.close(); ps.close();
        logger.logCreate(null, "projects", "Saved: " + p.getTitle());
    }

    public void assignEmployee(Long projectId, Long employeeId, String role) throws SQLException {
        String sql = "INSERT INTO employee_projects "
                   + "(project_id, employee_id, assigned_role, assigned_date) "
                   + "VALUES (?,?,?,CURDATE())";
        Connection conn = DbInit.getInstance().getConnection();
        PreparedStatement ps = conn.prepareStatement(sql);
        ps.setLong(1, projectId);
        ps.setLong(2, employeeId);
        ps.setString(3, role);
        ps.executeUpdate(); ps.close();
        logger.logCreate(null, "employee_projects",
                "Emp " + employeeId + " -> Project " + projectId + " as " + role);
    }

    public List<Employee> getTeamByProject(Long projectId) throws SQLException {
        String sql = "SELECT employee_id FROM employee_projects WHERE project_id = ?";
        Connection conn = DbInit.getInstance().getConnection();
        PreparedStatement ps = conn.prepareStatement(sql);
        ps.setLong(1, projectId);
        ResultSet rs = ps.executeQuery();
        List<Employee> list = new ArrayList<>();
        while (rs.next()) list.add(empDAO.findById(rs.getLong("employee_id")));
        rs.close(); ps.close();
        return list;
    }

    public List<Project> findAllActive() throws SQLException {
        String sql = "SELECT * FROM projects WHERE is_active = 1 ORDER BY deadline ASC";
        Connection conn = DbInit.getInstance().getConnection();
        Statement st = conn.createStatement();
        ResultSet rs = st.executeQuery(sql);
        List<Project> list = new ArrayList<>();
        while (rs.next()) list.add(mapRow(rs));
        rs.close(); st.close();
        return list;
    }

    public Project findById(Long id) throws SQLException {
        String sql = "SELECT * FROM projects WHERE id = ?";
        Connection conn = DbInit.getInstance().getConnection();
        PreparedStatement ps = conn.prepareStatement(sql);
        ps.setLong(1, id);
        ResultSet rs = ps.executeQuery();
        Project p = rs.next() ? mapRow(rs) : null;
        rs.close(); ps.close();
        return p;
    }

    public void updateStatus(Long projectId, String status, Long actorId) throws SQLException {
        String sql = "UPDATE projects SET status = ? WHERE id = ?";
        Connection conn = DbInit.getInstance().getConnection();
        PreparedStatement ps = conn.prepareStatement(sql);
        ps.setString(1, status.toUpperCase());
        ps.setLong(2, projectId);
        ps.executeUpdate(); ps.close();
        logger.logUpdate(actorId, "projects", "Project " + projectId + " -> " + status);
    }

    private Project mapRow(ResultSet rs) throws SQLException {
        Department dept = deptDAO.findById(rs.getLong("department_id"));
        Project p = new Project(rs.getString("title"), dept,
                rs.getDate("start_date").toLocalDate(),
                rs.getDate("deadline").toLocalDate());
        p.setId(rs.getLong("id"));
        p.setDescription(rs.getString("description"));
        p.setBudget(rs.getBigDecimal("budget"));
        p.setStatus(rs.getString("status"));
        p.setActive(rs.getBoolean("is_active"));
        return p;
    }
}
