package hrms.service;

import hrms.dao.AttendanceDAO;
import hrms.dao.PerformanceReviewDAO;
import hrms.domain.Attendance;
import hrms.domain.Employee;
import hrms.domain.PerformanceReview;

import java.sql.SQLException;
import java.util.List;

/**
 * PerformanceService.java
 * package: hrms.service
 */
public class PerformanceService {

    private final PerformanceReviewDAO perfDAO = new PerformanceReviewDAO();

    public void addReview(PerformanceReview review) throws SQLException {
        perfDAO.save(review);
        // overall_rating is STORED — DB calculates automatically
    }

    public List<PerformanceReview> getByEmployee(Long empId) throws SQLException {
        return perfDAO.findByEmployee(empId);
    }

    public List<PerformanceReview> getByPeriod(String period) throws SQLException {
        return perfDAO.findByPeriod(period);
    }
}
