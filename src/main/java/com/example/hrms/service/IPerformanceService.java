package com.example.hrms.service;

import com.example.hrms.common.dto.ServiceResponse;
import com.example.hrms.dto.PerformanceReviewDto;
import com.example.hrms.entity.Employee;
import com.example.hrms.entity.PerformanceReview;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.Optional;

public interface IPerformanceService {

ServiceResponse<PerformanceReviewDto> createPerformanceReview(PerformanceReviewDto dto,
                                                                   String role, Long reviewerId);

    List<PerformanceReview> getReviewList(String role, Long empId);

    List<Employee> getReviewableEmployees(String role, Long reviewerId);

ServiceResponse<PerformanceReviewDto> findPage(String keyword, Pageable pageable);

    Optional<PerformanceReview> findById(Long id);

PerformanceReview submitReview(Long actorId, Long targetId, String period,
                                   int technical, int softSkills, String feedback);

    ServiceResponse<PerformanceReviewDto> createReview(PerformanceReviewDto dto, Long actorId);

    List<PerformanceReview> getVisibleByPeriod(Long viewerId, String period);

    List<PerformanceReview> getPendingForHr(Long hrUserId);

    void approveReview(Long hrUserId, Long reviewId);

    void editAndFinalizeReview(Long hrUserId, Long reviewId, int technical, int softSkills, String feedback);
}
