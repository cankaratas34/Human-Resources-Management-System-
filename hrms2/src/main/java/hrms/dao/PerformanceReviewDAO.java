package hrms.dao;

import hrms.db.DbInit;
import hrms.domain.Employee;
import hrms.domain.PerformanceReview;
import hrms.singleton.AppLogger;

import java.sql.*;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;

public class PerformanceReviewDAO {

    private final AppLogger   logger = AppLogger.getInstance();
    private final EmployeeDAO empDAO = new EmployeeDAO();

    private void ensureWorkflowSchema() throws SQLException {
        Connection conn = DbInit.getInstance().getConnection();
        Statement st = conn.createStatement();
        st.execute("IF COL_LENGTH('dbo.performance_reviews', 'overall_rating') IS NULL "
                + "ALTER TABLE dbo.performance_reviews ADD overall_rating AS "
                + "CAST((CAST(technical_score AS DECIMAL(10,2)) + CAST(soft_skills_score AS DECIMAL(10,2))) / 2.0 AS DECIMAL(10,2));");
        st.execute("IF COL_LENGTH('dbo.performance_reviews', 'workflow_status') IS NULL "
                + "ALTER TABLE dbo.performance_reviews ADD workflow_status NVARCHAR(30) NULL;");
        st.execute("IF COL_LENGTH('dbo.performance_reviews', 'hr_action') IS NULL "
                + "ALTER TABLE dbo.performance_reviews ADD hr_action NVARCHAR(20) NULL;");
        st.execute("IF COL_LENGTH('dbo.performance_reviews', 'submitted_by_id') IS NULL "
                + "ALTER TABLE dbo.performance_reviews ADD submitted_by_id BIGINT NULL;");
        st.execute("IF COL_LENGTH('dbo.performance_reviews', 'finalized_by_id') IS NULL "
                + "ALTER TABLE dbo.performance_reviews ADD finalized_by_id BIGINT NULL;");
        st.execute("IF COL_LENGTH('dbo.performance_reviews', 'submitted_at') IS NULL "
                + "ALTER TABLE dbo.performance_reviews ADD submitted_at DATETIME NULL;");
        st.execute("IF COL_LENGTH('dbo.performance_reviews', 'finalized_at') IS NULL "
                + "ALTER TABLE dbo.performance_reviews ADD finalized_at DATETIME NULL;");
        st.execute("UPDATE dbo.performance_reviews SET workflow_status = 'DIRECT_HR_FINAL' WHERE workflow_status IS NULL;");
        st.execute("UPDATE dbo.performance_reviews SET submitted_by_id = reviewer_id WHERE submitted_by_id IS NULL;");
        st.execute("UPDATE dbo.performance_reviews SET submitted_at = CURRENT_TIMESTAMP WHERE submitted_at IS NULL;");
        st.close();
    }

    // overall_rating INSERT icinde yoktur — STORED sutundur
    public void save(PerformanceReview review) throws SQLException {
        ensureWorkflowSchema();
        String sql = "INSERT INTO performance_reviews "
                   + "(employee_id, reviewer_id, review_period, "
                   + " technical_score, soft_skills_score, feedback, review_date, "
                   + " workflow_status, hr_action, submitted_by_id, finalized_by_id, submitted_at, finalized_at) "
                   + "VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?)";
        Connection conn = DbInit.getInstance().getConnection();
        PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
        ps.setLong(1,   review.getEmployee().getId());
        ps.setLong(2,   review.getReviewer().getId());
        ps.setString(3, review.getReviewPeriod());
        ps.setInt(4,    review.getTechnicalScore());
        ps.setInt(5,    review.getSoftSkillsScore());
        ps.setString(6, review.getFeedback());
        ps.setDate(7,   Date.valueOf(review.getReviewDate()));
        ps.setString(8, review.getWorkflowStatus());
        ps.setString(9, review.getHrAction());
        if (review.getSubmittedBy() != null) ps.setLong(10, review.getSubmittedBy().getId());
        else ps.setLong(10, review.getReviewer().getId());
        if (review.getFinalizedBy() != null) ps.setLong(11, review.getFinalizedBy().getId());
        else ps.setNull(11, Types.BIGINT);
        ps.setTimestamp(12, Timestamp.valueOf(java.time.LocalDateTime.now()));
        if (review.getFinalizedBy() != null) ps.setTimestamp(13, Timestamp.valueOf(java.time.LocalDateTime.now()));
        else ps.setNull(13, Types.TIMESTAMP);
        ps.executeUpdate();
        ResultSet rs = ps.getGeneratedKeys();
        if (rs.next()) review.setId(rs.getLong(1));
        rs.close(); ps.close();

        // STORED overall_rating degerini okumak icin kaydi tekrar getir
        PerformanceReview saved = findById(review.getId());
        if (saved != null) review.setOverallRating(saved.getOverallRating());

        logger.logCreate(review.getReviewer().getId(), "performance_reviews",
                review.getEmployee().getFullName() + " | " + review.getReviewPeriod()
                + " | Overall: " + review.getOverallRating());
    }

    public PerformanceReview findById(Long id) throws SQLException {
        ensureWorkflowSchema();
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
        ensureWorkflowSchema();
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
        ensureWorkflowSchema();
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

    public List<PerformanceReview> findRecentReviews() throws SQLException {
        ensureWorkflowSchema();
        String sql = "SELECT TOP 100 * FROM performance_reviews ORDER BY review_date DESC";
        Connection conn = DbInit.getInstance().getConnection();
        PreparedStatement ps = conn.prepareStatement(sql);
        ResultSet rs = ps.executeQuery();
        List<PerformanceReview> list = new ArrayList<>();
        while (rs.next()) list.add(mapRow(rs));
        rs.close(); ps.close();
        return list;
    }

    public List<PerformanceReview> findByReviewer(Long reviewerId) throws SQLException {
        ensureWorkflowSchema();
        String sql = "SELECT * FROM performance_reviews WHERE reviewer_id = ? ORDER BY review_date DESC, id DESC";
        Connection conn = DbInit.getInstance().getConnection();
        PreparedStatement ps = conn.prepareStatement(sql);
        ps.setLong(1, reviewerId);
        ResultSet rs = ps.executeQuery();
        List<PerformanceReview> list = new ArrayList<>();
        while (rs.next()) list.add(mapRow(rs));
        rs.close(); ps.close();
        return list;
    }

    public List<PerformanceReview> findPendingForHr() throws SQLException {
        ensureWorkflowSchema();
        String sql = "SELECT * FROM performance_reviews WHERE workflow_status = 'PENDING_HR' ORDER BY review_date DESC, id DESC";
        Connection conn = DbInit.getInstance().getConnection();
        PreparedStatement ps = conn.prepareStatement(sql);
        ResultSet rs = ps.executeQuery();
        List<PerformanceReview> list = new ArrayList<>();
        while (rs.next()) list.add(mapRow(rs));
        rs.close(); ps.close();
        return list;
    }

    public void approveReview(Long reviewId, Long hrUserId) throws SQLException {
        ensureWorkflowSchema();
        String sql = "UPDATE performance_reviews "
                + "SET workflow_status = 'APPROVED_FINAL', hr_action = 'APPROVE', finalized_by_id = ?, finalized_at = CURRENT_TIMESTAMP "
                + "WHERE id = ? AND workflow_status = 'PENDING_HR'";
        Connection conn = DbInit.getInstance().getConnection();
        PreparedStatement ps = conn.prepareStatement(sql);
        ps.setLong(1, hrUserId);
        ps.setLong(2, reviewId);
        int updated = ps.executeUpdate();
        ps.close();
        if (updated == 0) {
            throw new SQLException("Review is not pending HR approval or no longer exists.");
        }
    }

    public void editAndFinalizeReview(Long reviewId, Long hrUserId, int technicalScore, int softSkillsScore, String feedback)
            throws SQLException {
        ensureWorkflowSchema();
        String sql = "UPDATE performance_reviews "
                + "SET technical_score = ?, soft_skills_score = ?, feedback = ?, "
                + "workflow_status = 'EDITED_FINAL', hr_action = 'EDIT', finalized_by_id = ?, finalized_at = CURRENT_TIMESTAMP "
                + "WHERE id = ? AND workflow_status = 'PENDING_HR'";
        Connection conn = DbInit.getInstance().getConnection();
        PreparedStatement ps = conn.prepareStatement(sql);
        ps.setInt(1, technicalScore);
        ps.setInt(2, softSkillsScore);
        ps.setString(3, feedback);
        ps.setLong(4, hrUserId);
        ps.setLong(5, reviewId);
        int updated = ps.executeUpdate();
        ps.close();
        if (updated == 0) {
            throw new SQLException("Review is not pending HR approval or no longer exists.");
        }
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
            .workflowStatus(rs.getString("workflow_status"))
            .hrAction(rs.getString("hr_action"))
            .build();
        r.setOverallRating(readOverallRating(rs));
        long submittedById = rs.getLong("submitted_by_id");
        if (!rs.wasNull()) r.setSubmittedBy(empDAO.findById(submittedById));
        long finalizedById = rs.getLong("finalized_by_id");
        if (!rs.wasNull()) r.setFinalizedBy(empDAO.findById(finalizedById));

        if (r.getWorkflowStatus() == null || r.getWorkflowStatus().isBlank()) {
            r.setWorkflowStatus("DIRECT_HR_FINAL");
        }
        return r;
    }

    private BigDecimal readOverallRating(ResultSet rs) throws SQLException {
        ResultSetMetaData metaData = rs.getMetaData();
        for (int i = 1; i <= metaData.getColumnCount(); i++) {
            if ("overall_rating".equalsIgnoreCase(metaData.getColumnName(i))) {
                BigDecimal value = rs.getBigDecimal("overall_rating");
                if (value != null) {
                    return value;
                }
                break;
            }
        }

        BigDecimal technical = BigDecimal.valueOf(rs.getInt("technical_score"));
        BigDecimal soft = BigDecimal.valueOf(rs.getInt("soft_skills_score"));
        return technical.add(soft)
                .divide(BigDecimal.valueOf(2), 2, RoundingMode.HALF_UP);
    }
}
