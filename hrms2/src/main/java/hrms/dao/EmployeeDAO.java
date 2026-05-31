package hrms.dao;

import hrms.db.DbInit;
import hrms.domain.Department;
import hrms.domain.Employee;
import hrms.domain.Role;
import hrms.singleton.AppLogger;

import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class EmployeeDAO {

    private final AppLogger    logger  = AppLogger.getInstance();
    private final DepartmentDAO deptDAO = new DepartmentDAO();
    private final RoleDAO       roleDAO = new RoleDAO();

    public void save(Employee emp) throws SQLException {
        String sql = "INSERT INTO employees "
                + "(first_name, last_name, national_id, email, phone, gender, "
                + " birth_date, blood_type, address, profile_image_path, "
                + " hire_date, base_salary, employment_status, "
                + " department_id, role_id, username, password_hash, "
                + " system_role, is_active) "
                + "VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)";

        Connection conn = DbInit.getInstance().getConnection();
        PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
        ps.setString(1,   emp.getFirstName());
        ps.setString(2,   emp.getLastName());
        ps.setString(3,   emp.getNationalId());
        ps.setString(4,   emp.getEmail());

        if (emp.getPhone() != null)   ps.setString(5, emp.getPhone());
        else                          ps.setNull(5, Types.VARCHAR);

        ps.setString(6,   emp.getGender().toUpperCase());
        ps.setDate(7,     Date.valueOf(emp.getBirthDate()));

        if (emp.getBloodType() != null) ps.setString(8, emp.getBloodType());
        else                            ps.setNull(8, Types.VARCHAR);

        if (emp.getAddress() != null)   ps.setString(9, emp.getAddress());
        else                            ps.setNull(9, Types.VARCHAR);

        if (emp.getProfileImagePath() != null) ps.setString(10, emp.getProfileImagePath());
        else                                    ps.setNull(10, Types.VARCHAR);

        ps.setDate(11,      Date.valueOf(emp.getHireDate()));
        ps.setBigDecimal(12, emp.getBaseSalary());
        ps.setString(13,    emp.getEmploymentStatus().toUpperCase());
        ps.setLong(14,      emp.getDepartment().getId());
        ps.setLong(15,      emp.getRole().getId());
        ps.setString(16,    emp.getUsername());
        ps.setString(17,    emp.getPasswordHash());
        ps.setString(18,    emp.getSystemRole().toUpperCase());
        ps.setBoolean(19,   emp.isActive());
        ps.executeUpdate();

        ResultSet rs = ps.getGeneratedKeys();
        if (rs.next()) emp.setId(rs.getLong(1));
        rs.close(); ps.close();

        // trg_after_employee_insert burada tetiklenir -> leave_balance satirlari otomatik olusturulur
        logger.logCreate(emp.getId(), "employees",
                emp.getFullName() + " added [" + emp.getEmploymentStatus() + "]");
    }

    public void updateManager(Employee emp) throws SQLException {
        String sql = "UPDATE employees SET manager_id = ? WHERE id = ?";
        Connection conn = DbInit.getInstance().getConnection();
        PreparedStatement ps = conn.prepareStatement(sql);
        if (emp.getManager() != null) ps.setLong(1, emp.getManager().getId());
        else                          ps.setNull(1, Types.BIGINT);
        ps.setLong(2, emp.getId());
        ps.executeUpdate(); ps.close();
    }

    // base_salary degistiginde trg_salary_change otomatik tetiklenir
    public void updateSalary(Employee emp) throws SQLException {
        String sql = "UPDATE employees SET base_salary = ? WHERE id = ?";
        Connection conn = DbInit.getInstance().getConnection();
        PreparedStatement ps = conn.prepareStatement(sql);
        ps.setBigDecimal(1, emp.getBaseSalary());
        ps.setLong(2, emp.getId());
        ps.executeUpdate(); ps.close();
        // Tetikleyici, audit_log'a otomatik olarak kayıt yazar.
    }

    // Mevcut softDelete metodun (Bunu kullanacağız)
    public void softDelete(Long empId, Long actorId) throws SQLException {
        String sql = "UPDATE employees SET is_active = 0 WHERE id = ?";
        Connection conn = DbInit.getInstance().getConnection();
        PreparedStatement ps = conn.prepareStatement(sql);
        ps.setLong(1, empId);
        ps.executeUpdate();
        ps.close();

        // Bu satır audit_logs tablosuna kimin sildiğini yazar
        logger.logDelete(actorId, "employees", "Soft-deleted employee id=" + empId);
    }

    public void activate(Long empId) throws SQLException {
        String sql = "UPDATE employees SET is_active = 1 WHERE id = ?";
        Connection conn = DbInit.getInstance().getConnection();
        PreparedStatement ps = conn.prepareStatement(sql);
        ps.setLong(1, empId);
        ps.executeUpdate();
        ps.close();
    }

    public Employee findById(Long id) throws SQLException {
        String sql = "SELECT * FROM employees WHERE id = ?";
        Connection conn = DbInit.getInstance().getConnection();
        PreparedStatement ps = conn.prepareStatement(sql);
        ps.setLong(1, id);
        ResultSet rs = ps.executeQuery();
        Employee emp = rs.next() ? mapRow(rs) : null;
        rs.close(); ps.close();
        return emp;
    }

    public Employee findByUsername(String username) throws SQLException {
        String sql = "SELECT * FROM employees WHERE username = ? AND is_active = 1";
        Connection conn = DbInit.getInstance().getConnection();
        PreparedStatement ps = conn.prepareStatement(sql);
        ps.setString(1, username);
        ResultSet rs = ps.executeQuery();
        Employee emp = rs.next() ? mapRow(rs) : null;
        rs.close(); ps.close();
        return emp;
    }

    public List<Employee> findAllActive() throws SQLException {
        String sql = "SELECT * FROM employees WHERE is_active = 1 "
                   + "ORDER BY last_name, first_name";
        Connection conn = DbInit.getInstance().getConnection();
        PreparedStatement ps = conn.prepareStatement(sql);
        ResultSet rs = ps.executeQuery();
        List<Employee> list = new ArrayList<>();
        while (rs.next()) list.add(mapRow(rs));
        rs.close(); ps.close();
        return list;
    }

    public List<Employee> findAllInactive() throws SQLException {
        String sql = "SELECT * FROM employees WHERE is_active = 0 ORDER BY first_name, last_name";
        Connection conn = DbInit.getInstance().getConnection();
        PreparedStatement ps = conn.prepareStatement(sql);
        ResultSet rs = ps.executeQuery();
        List<Employee> list = new ArrayList<>();
        while (rs.next()) list.add(mapRow(rs));
        rs.close(); ps.close();
        return list;
    }

    public List<Employee> findByDepartment(Long deptId) throws SQLException {
        String sql = "SELECT * FROM employees WHERE department_id = ? AND is_active = 1";
        Connection conn = DbInit.getInstance().getConnection();
        PreparedStatement ps = conn.prepareStatement(sql);
        ps.setLong(1, deptId);
        ResultSet rs = ps.executeQuery();
        List<Employee> list = new ArrayList<>();
        while (rs.next()) list.add(mapRow(rs));
        rs.close(); ps.close();
        return list;
    }

    public List<Employee> findByDepartmentForReporting(Long deptId) throws SQLException {
        String sql = "SELECT * FROM employees WHERE department_id = ? ORDER BY last_name, first_name";
        Connection conn = DbInit.getInstance().getConnection();
        PreparedStatement ps = conn.prepareStatement(sql);
        ps.setLong(1, deptId);
        ResultSet rs = ps.executeQuery();
        List<Employee> list = new ArrayList<>();
        while (rs.next()) list.add(mapRow(rs));
        rs.close(); ps.close();
        return list;
    }

    // ResultSet satirini Builder deseni kullanarak Employee nesnesine donusturur
    private Employee mapRow(ResultSet rs) throws SQLException {
        long empId = rs.getLong("id");
        long deptId = rs.getLong("department_id");
        long roleId = rs.getLong("role_id");

        Department dept = deptDAO.findById(deptId);
        if (dept == null) {
            throw new SQLException("Department not found for employee " + empId + " (dept_id=" + deptId + ")");
        }

        Role role = roleDAO.findById(roleId);
        if (role == null) {
            throw new SQLException("Role not found for employee " + empId + " (role_id=" + roleId + ")");
        }

        Date bd = rs.getDate("birth_date");
        LocalDate birthDate = (bd != null) ? bd.toLocalDate() : LocalDate.of(1990, 1, 1);

        String username = rs.getString("username");
        if (username == null || username.trim().isEmpty()) {
            username = "user" + empId;
        }

        Employee emp = new Employee.Builder(
                rs.getString("national_id"),
                rs.getString("email"))
            .id(empId)
            .firstName(rs.getString("first_name"))
            .lastName(rs.getString("last_name"))
            .phone(rs.getString("phone"))
            .gender(rs.getString("gender"))
            .birthDate(birthDate)
            .bloodType(rs.getString("blood_type"))
            .address(rs.getString("address"))
            .profileImagePath(rs.getString("profile_image_path"))
            .hireDate(rs.getDate("hire_date").toLocalDate())
            .baseSalary(rs.getBigDecimal("base_salary"))
            .employmentStatus(rs.getString("employment_status"))
            .department(dept)
            .role(role)
            .username(username)
            .passwordHash(rs.getString("password_hash"))
            .systemRole(rs.getString("system_role"))
            .build();

        emp.setActive(rs.getBoolean("is_active"));

        // Sonsuz ozyinelemeyi onlemek icin yoneticiye sadece yuzeysel (ID bazli) referans tutulur
        long mgId = rs.getLong("manager_id");
        if (!rs.wasNull()) {
            Employee placeholder = new Employee.Builder("00000000000", "mgr@placeholder.com")
                .id(mgId).firstName("Manager").lastName("#" + mgId)
                .department(dept).role(role)
                .username("mgr" + mgId).passwordHash("").build();
            emp.setManager(placeholder);
        }
        return emp;
    }

    public void updateRoleAndDepartment(Long empId, Long deptId, Long roleId) throws SQLException {
        String sql = "UPDATE employees SET department_id = ?, role_id = ? WHERE id = ?";
        Connection conn = DbInit.getInstance().getConnection();
        PreparedStatement ps = conn.prepareStatement(sql);
        ps.setLong(1, deptId);
        ps.setLong(2, roleId);
        ps.setLong(3, empId);
        ps.executeUpdate();
        ps.close();
    }

    public void updateEmployee(Employee emp) throws SQLException {
        String sql = "UPDATE employees SET "
                + "first_name = ?, last_name = ?, phone = ?, gender = ?, "
                + "birth_date = ?, blood_type = ?, address = ?, profile_image_path = ?, "
                + "hire_date = ?, base_salary = ?, employment_status = ?, "
                + "department_id = ?, role_id = ?, username = ?, password_hash = ?, system_role = ? "
                + "WHERE id = ?";
        Connection conn = DbInit.getInstance().getConnection();
        PreparedStatement ps = conn.prepareStatement(sql);
        ps.setString(1, emp.getFirstName());
        ps.setString(2, emp.getLastName());
        if (emp.getPhone() != null) ps.setString(3, emp.getPhone());
        else ps.setNull(3, Types.VARCHAR);
        ps.setString(4, emp.getGender().toUpperCase());
        ps.setDate(5, Date.valueOf(emp.getBirthDate()));
        if (emp.getBloodType() != null) ps.setString(6, emp.getBloodType());
        else ps.setNull(6, Types.VARCHAR);
        if (emp.getAddress() != null) ps.setString(7, emp.getAddress());
        else ps.setNull(7, Types.VARCHAR);
        if (emp.getProfileImagePath() != null) ps.setString(8, emp.getProfileImagePath());
        else ps.setNull(8, Types.VARCHAR);
        ps.setDate(9, Date.valueOf(emp.getHireDate()));
        ps.setBigDecimal(10, emp.getBaseSalary());
        ps.setString(11, emp.getEmploymentStatus().toUpperCase());
        ps.setLong(12, emp.getDepartment().getId());
        ps.setLong(13, emp.getRole().getId());
        ps.setString(14, emp.getUsername());
        ps.setString(15, emp.getPasswordHash());
        ps.setString(16, emp.getSystemRole().toUpperCase());
        ps.setLong(17, emp.getId());
        int updated = ps.executeUpdate();
        ps.close();

        if (updated == 0) {
            throw new SQLException("Employee update failed: no rows affected for id=" + emp.getId());
        }
    }
}
