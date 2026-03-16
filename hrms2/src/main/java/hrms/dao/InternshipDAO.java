package hrms.dao;

import hrms.db.DbInit;
import hrms.domain.*;
import hrms.singleton.AppLogger;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/**
 * InternshipDAO.java
 * package: hrms.dao
 * trg_internship_check BEFORE INSERT — only INTERN employees allowed.
 */
public class InternshipDAO {

    private final AppLogger   logger = AppLogger.getInstance();
    private final EmployeeDAO empDAO = new EmployeeDAO();

    public void save(Internship i) throws SQLException {
        String sql = "INSERT INTO internships "
                   + "(employee_id, university_name, department_name, student_number, "
                   + " supervisor_id, start_date, end_date, status, performance_note) "
                   + "VALUES (?,?,?,?,?,?,?,?,?)";
        Connection conn = DbInit.getInstance().getConnection();
        PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
        ps.setLong(1,   i.getEmployee().getId());
        ps.setString(2, i.getUniversityName());
        ps.setString(3, i.getDepartmentName());
        ps.setString(4, i.getStudentNumber());
        if (i.getSupervisor() != null) ps.setLong(5, i.getSupervisor().getId());
        else                           ps.setNull(5, Types.BIGINT);
        ps.setDate(6,   Date.valueOf(i.getStartDate()));
        ps.setDate(7,   Date.valueOf(i.getEndDate()));
        ps.setString(8, i.getStatus().toUpperCase());
        ps.setString(9, i.getPerformanceNote());
        try {
            ps.executeUpdate();
        } catch (SQLException e) {
            if (e.getMessage() != null && e.getMessage().contains("INTERN"))
                throw new IllegalArgumentException(
                    "Only INTERN employees can have internship records: "
                    + i.getEmployee().getFullName());
            throw e;
        }
        ResultSet rs = ps.getGeneratedKeys();
        if (rs.next()) i.setId(rs.getLong(1));
        rs.close(); ps.close();
        logger.logCreate(null, "internships", i.getEmployee().getFullName()
                + " @ " + i.getUniversityName());
    }

    public Internship findByEmployeeId(Long empId) throws SQLException {
        String sql = "SELECT * FROM internships WHERE employee_id = ?";
        Connection conn = DbInit.getInstance().getConnection();
        PreparedStatement ps = conn.prepareStatement(sql);
        ps.setLong(1, empId);
        ResultSet rs = ps.executeQuery();
        Internship result = rs.next() ? mapRow(rs) : null;
        rs.close(); ps.close();
        return result;
    }

    public List<Internship> findAllActive() throws SQLException {
        String sql = "SELECT * FROM internships WHERE status = 'ACTIVE'";
        Connection conn = DbInit.getInstance().getConnection();
        Statement st = conn.createStatement();
        ResultSet rs = st.executeQuery(sql);
        List<Internship> list = new ArrayList<>();
        while (rs.next()) list.add(mapRow(rs));
        rs.close(); st.close();
        return list;
    }

    private Internship mapRow(ResultSet rs) throws SQLException {
        Employee emp = empDAO.findById(rs.getLong("employee_id"));
        Internship.Builder b = new Internship.Builder(emp, rs.getString("university_name"))
            .id(rs.getLong("id"))
            .departmentName(rs.getString("department_name"))
            .studentNumber(rs.getString("student_number"))
            .dates(rs.getDate("start_date").toLocalDate(),
                   rs.getDate("end_date").toLocalDate())
            .status(rs.getString("status"))
            .performanceNote(rs.getString("performance_note"));
        long supId = rs.getLong("supervisor_id");
        if (!rs.wasNull()) b.supervisor(empDAO.findById(supId));
        return b.build();
    }
}
