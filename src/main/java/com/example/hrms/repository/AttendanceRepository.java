package com.example.hrms.repository;

import com.example.hrms.entity.Attendance;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface AttendanceRepository extends GenericRepository<Attendance> {

    Optional<Attendance> findByEmployeeIdAndWorkDate(Long employeeId, LocalDate workDate);

    List<Attendance> findByEmployeeIdOrderByWorkDateDesc(Long employeeId);

    List<Attendance> findByWorkDateBetweenOrderByWorkDateDesc(LocalDate start, LocalDate end);

    List<Attendance> findAllByOrderByWorkDateDesc();

    List<Attendance> findByStatus(String status);

    List<Attendance> findByEmployeeIdAndWorkDateBetween(Long employeeId, LocalDate start, LocalDate end);

    @Query(value = """
        SELECT COUNT(*) FROM attendance
        WHERE employee_id = :empId
          AND status = :status
          AND MONTH(work_date) = :month
          AND YEAR(work_date) = :year
        """, nativeQuery = true)
    int countByEmployeeStatusMonth(@Param("empId") Long empId,
                                    @Param("status") String status,
                                    @Param("month") int month,
                                    @Param("year") int year);
}
