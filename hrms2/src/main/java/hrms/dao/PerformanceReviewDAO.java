package hrms.dao;

import hrms.db.DbInit;
import hrms.domain.Employee;
import hrms.domain.PerformanceReview;
import hrms.singleton.AppLogger;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/**
 * PerformanceReviewDAO.java
 * package: hrms.dao
 *
 * overall_rating is STORED — do NOT include in INSERT.
 * After INSERT, fetch back to get DB-calculated value.
 */
public class PerformanceReviewDAO {

    private final AppLogger   logger = AppLogger.getInstance();
    private final EmployeeDAO empDAO = new EmployeeDAO();

    // overall_rating NOT in INSERT — STORED column
    public void save(PerformanceReview review) throws SQLException {
        String sql = "INSERT INTO performance_reviews "
                   + "(employee_id, reviewer_id, review_period, "
                   + " technical_score, soft_skills_score, feedback, review_date) "
                   + "VALUES (?,?,?,?,?,?,?)";
        Connection conn = DbInit.getInstance().getConnection();
        PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
        ps.setLong(1,   review.getEmployee().getId());
        ps.setLong(2,   review.getReviewer().getId());
        ps.setString(3, review.getReviewPeriod());
        ps.setInt(4,    review.getTechnicalScore());
        ps.setInt(5,    review.getSoftSkillsScore());
        ps.setString(6, review.getFeedback());
        ps.setDate(7,   Date.valueOf(review.getReviewDate()));
        ps.executeUpdate();
        ResultSet rs = ps.getGeneratedKeys();
        if (rs.next()) review.setId(rs.getLong(1));
        rs.close(); ps.close();

        // Fetch back to read STORED overall_rating
        PerformanceReview saved = findById(review.getId());
        if (saved != null) review.setOverallRating(saved.getOverallRating());

        logger.logCreate(review.getReviewer().getId(), "performance_reviews",
                review.getEmployee().getFullName() + " | " + review.getReviewPeriod()
                + " | Overall: " + review.getOverallRating());
    }

    public PerformanceReview findById(Long id) throws SQLException {
        String sql = "SELECT * FROM performance_reviews WHERE id = ?";
        Connection conn = DbInit.getInstance().getConnection();
        PreparedStatement ps = conn.prepareStatement(sql);
        ps.setLong(1, id);
        ResultSet rs = ps.executeQuery();
        PerformanceReview r = rs.next() ? mapRow(rs) : null;
        rs.close(); ps.close();
        return r;
    }

    public List<PerformanceReview> findByEmployee(Long empId) throws SQLException {
        String sql = "SELECT * FROM performance_reviews WHERE employee_id = ? "
                   + "ORDER BY review_date DESC";
        Connection conn = DbInit.getInstance().getConnection();
        PreparedStatement ps = conn.prepareStatement(sql);
        ps.setLong(1, empId);
        ResultSet rs = ps.executeQuery();
        List<PerformanceReview> list = new ArrayList<>();
        while (rs.next()) list.add(mapRow(rs));
        rs.close(); ps.close();
        return list;
    }

    public List<PerformanceReview> findByPeriod(String period) throws SQLException {
        String sql = "SELECT * FROM performance_reviews WHERE review_period = ?";
        Connection conn = DbInit.getInstance().getConnection();
        PreparedStatement ps = conn.prepareStatement(sql);
        ps.setString(1, period);
        ResultSet rs = ps.executeQuery();
        List<PerformanceReview> list = new ArrayList<>();
        while (rs.next()) list.add(mapRow(rs));
        rs.close(); ps.close();
        return list;
    }

    private PerformanceReview mapRow(ResultSet rs) throws SQLException {
        Employee emp = empDAO.findById(rs.getLong("employee_id"));
        Employee rev = empDAO.findById(rs.getLong("reviewer_id"));
        PerformanceReview r = new PerformanceReview.Builder(emp, rev, rs.getString("review_period"))
            .id(rs.getLong("id"))
            .technicalScore(rs.getInt("technical_score"))
            .softSkillsScore(rs.getInt("soft_skills_score"))
            .feedback(rs.getString("feedback"))
            .reviewDate(rs.getDate("review_date").toLocalDate())
            .build();
        r.setOverallRating(rs.getBigDecimal("overall_rating")); // STORED — read from DB
        return r;
    }
}
