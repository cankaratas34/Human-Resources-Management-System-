package com.example.hrms.service.impl;

import com.example.hrms.common.dto.PaginationMeta;
import com.example.hrms.common.dto.ServiceResponse;
import com.example.hrms.dto.PerformanceReviewDto;
import com.example.hrms.entity.Employee;
import com.example.hrms.entity.ManagerNotification;
import com.example.hrms.entity.PerformanceReview;
import com.example.hrms.repository.EmployeeRepository;
import com.example.hrms.repository.ManagerNotificationRepository;
import com.example.hrms.repository.PerformanceReviewRepository;
import com.example.hrms.service.IPerformanceService;
import com.example.hrms.specification.PerformanceReviewSpecification;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Slf4j
@Service
@Transactional
@RequiredArgsConstructor
public class PerformanceServiceImpl implements IPerformanceService {

    private final PerformanceReviewRepository performanceReviewRepository;
    private final EmployeeRepository employeeRepository;
    private final ManagerNotificationRepository notificationRepository;

@Override
    public ServiceResponse<PerformanceReviewDto> createPerformanceReview(PerformanceReviewDto dto,
                                                                           String role, Long reviewerId) {
        if ("EMPLOYEE".equals(role) || "INTERN".equals(role))
            return ServiceResponse.failure("Performans değerlendirmesi oluşturma yetkiniz yok.");

        if (dto.getEmployeeId().equals(reviewerId))
            return ServiceResponse.failure("Kendinizi değerlendiremezsiniz.");

        Employee target = employeeRepository.findById(dto.getEmployeeId()).orElse(null);
        if (target == null) return ServiceResponse.failure("Çalışan bulunamadı.");
        String targetRole    = target.getSystemRole();
        boolean isInternReview = "INTERN".equals(targetRole);

        if ("MANAGER".equals(role)) {
            Employee reviewer  = findEmployee(reviewerId);
            Long reviewerDept  = reviewer.getDepartment() != null ? reviewer.getDepartment().getId() : null;
            Long targetDept    = target.getDepartment() != null ? target.getDepartment().getId() : null;
            boolean sameTeam   = target.getManager() != null
                    && target.getManager().getId().equals(reviewerId)
                    && reviewerDept != null
                    && reviewerDept.equals(targetDept);
            boolean deptIntern = isInternReview
                    && reviewerDept != null
                    && reviewerDept.equals(targetDept);
            if (!sameTeam && !deptIntern)
                return ServiceResponse.failure("Yalnızca departmanınızdaki çalışanları değerlendirebilirsiniz.");

        } else if ("HR_MANAGER".equals(role)) {
            Employee reviewer = findEmployee(reviewerId);
            boolean canReview = "MANAGER".equals(targetRole)
                    || (("EMPLOYEE".equals(targetRole) || "INTERN".equals(targetRole))
                        && target.getDepartment() != null
                        && reviewer.getDepartment() != null
                        && target.getDepartment().getId().equals(reviewer.getDepartment().getId()));
            if (!canReview)
                return ServiceResponse.failure(
                        "HR Uzmanı yalnızca departman yöneticilerini veya kendi departmanındaki çalışanları değerlendirebilir.");

        } else if ("HR_ADMIN".equals(role)) {
            if (!"HR_MANAGER".equals(targetRole))
                return ServiceResponse.failure("HR Direktörü yalnızca HR Uzmanlarını değerlendirebilir.");
        }

        LocalDate now           = LocalDate.now();
        String currentPeriod    = currentQuarter(now);
        int    currentYear      = now.getYear();
        int    dtoYear          = dto.getReviewYear() > 0 ? dto.getReviewYear() : currentYear;
        String dtoPeriod        = (dto.getReviewPeriod() != null && !dto.getReviewPeriod().isBlank())
                                  ? dto.getReviewPeriod() : currentPeriod;
        boolean isFuture = dtoYear > currentYear
                || (dtoYear == currentYear && dtoPeriod.compareTo(currentPeriod) > 0);
        if (isFuture)
            return ServiceResponse.failure(
                    "Yalnızca mevcut dönem veya geçmiş dönemler değerlendirilebilir.");

        boolean isPast = dtoYear < currentYear
                || (dtoYear == currentYear && dtoPeriod.compareTo(currentPeriod) < 0);
        if (isPast && !"HR_ADMIN".equals(role))
            return ServiceResponse.failure(
                    "Geçmiş dönemler yalnızca HR Admin tarafından değiştirilebilir.");

        BigDecimal score = resolveScore(dto);
        if (score == null || score.compareTo(BigDecimal.ONE) < 0 || score.compareTo(BigDecimal.TEN) > 0)
            return ServiceResponse.failure("Puan 1.00 ile 10.00 arasında olmalıdır.");

        String notes    = dto.getNotes() != null ? dto.getNotes() : dto.getFeedback();
        Employee reviewer = findEmployee(reviewerId);

        Optional<PerformanceReview> existing = performanceReviewRepository
                .findByEmployee_IdAndReviewPeriodAndReviewYear(
                        dto.getEmployeeId(), dtoPeriod, (short) dtoYear);

        if (existing.isPresent()) {
            PerformanceReview pr = existing.get();
            pr.setScore(score);
            pr.setNotes(notes);
            pr.setReviewDate(LocalDate.now());
            pr.setReviewer(reviewer);
            performanceReviewRepository.save(pr);
            log.info("Performance review updated | id={}, employeeId={}, period={}/{}",
                    pr.getId(), dto.getEmployeeId(), dtoPeriod, dtoYear);

            if (score.compareTo(new BigDecimal("5")) < 0)
                sendNotification(pr.getEmployee().getId(),
                        pr.getReviewYear() + " yılı " + pr.getReviewPeriod() + " dönemi performans"
                        + " değerlendirme puanınız " + String.format("%.2f", pr.getScore())
                        + "/10 olarak güncellendi. Lütfen yöneticinizle görüşün.");

            return ServiceResponse.successMessage("Bu dönem için mevcut değerlendirme güncellendi.");
        }

        PerformanceReview review = PerformanceReview.builder()
                .employee(target)
                .reviewer(reviewer)
                .reviewPeriod(dtoPeriod)
                .reviewYear((short) dtoYear)
                .score(score)
                .notes(notes)
                .reviewDate(LocalDate.now())
                .internReview(isInternReview)
                .build();
        performanceReviewRepository.save(review);
        log.info("Performance review created | id={}, employeeId={}, period={}/{}",
                review.getId(), dto.getEmployeeId(), dtoPeriod, dtoYear);

        if (score.compareTo(new BigDecimal("5")) < 0)
            sendNotification(review.getEmployee().getId(),
                    review.getReviewYear() + " yılı " + review.getReviewPeriod() + " dönemi performans"
                    + " değerlendirme puanınız " + String.format("%.2f", review.getScore())
                    + "/10 olarak belirlenmiştir. Lütfen yöneticinizle görüşün.");

        return ServiceResponse.successMessage("Performans değerlendirmesi kaydedildi.");
    }

@Override
    @Transactional(readOnly = true)
    public List<PerformanceReview> getReviewList(String role, Long empId) {
        return switch (role) {
            case "EMPLOYEE", "INTERN" ->
                    performanceReviewRepository.findByEmployeeId(empId);
            case "MANAGER" -> {
                Employee reviewer = employeeRepository.findById(empId)
                        .orElseThrow(() -> new EntityNotFoundException("Employee not found: " + empId));
                Long deptId = reviewer.getDepartment() != null ? reviewer.getDepartment().getId() : null;
                yield deptId != null
                        ? performanceReviewRepository.findByEmployeeIdOrManagerId(empId, empId, deptId)
                        : performanceReviewRepository.findByEmployeeId(empId);
            }
            case "HR_MANAGER" -> {
                Employee reviewer = employeeRepository.findById(empId)
                        .orElseThrow(() -> new EntityNotFoundException("Employee not found: " + empId));
                Long myDeptId = reviewer.getDepartment() != null ? reviewer.getDepartment().getId() : null;
                yield myDeptId != null
                        ? performanceReviewRepository.findForHrManager(empId, myDeptId)
                        : performanceReviewRepository.findAll();
            }
            default -> performanceReviewRepository.findAll();
        };
    }

@Override
    @Transactional(readOnly = true)
    public List<Employee> getReviewableEmployees(String role, Long reviewerId) {
        return switch (role) {
            case "MANAGER" -> {
                Employee me = findEmployee(reviewerId);
                Long myDeptId = me.getDepartment() != null ? me.getDepartment().getId() : null;
                yield myDeptId != null
                        ? employeeRepository.findReviewableByManager(reviewerId, myDeptId)
                        : employeeRepository.findByManager_Id(reviewerId);
            }
            case "HR_MANAGER" -> {
                Employee me = findEmployee(reviewerId);
                Long hrDeptId = me.getDepartment() != null ? me.getDepartment().getId() : null;
                yield hrDeptId != null
                        ? employeeRepository.findReviewableByHrManager(hrDeptId, reviewerId)
                        : employeeRepository.findBySystemRole("MANAGER");
            }
            case "HR_ADMIN" ->
                    employeeRepository.findBySystemRole("HR_MANAGER").stream()
                            .filter(e -> !e.getId().equals(reviewerId))
                            .toList();
            default -> List.of();
        };
    }

@Override
    @Transactional(readOnly = true)
    public ServiceResponse<PerformanceReviewDto> findPage(String keyword, Pageable pageable) {
        Specification<PerformanceReview> spec = PerformanceReviewSpecification.forPage(keyword);
        Page<PerformanceReview> pg = performanceReviewRepository.findAll(spec, pageable);
        PaginationMeta meta = PaginationMeta.builder()
                .page(pg.getNumber()).size(pg.getSize())
                .totalElements(pg.getTotalElements()).totalPages(pg.getTotalPages())
                .build();
        return ServiceResponse.successList(pg.map(this::toDto).getContent(), meta);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<PerformanceReview> findById(Long id) {
        return performanceReviewRepository.findById(id);
    }

@Override
    public PerformanceReview submitReview(Long actorId, Long targetId, String period,
                                           int technical, int softSkills, String feedback) {
        LocalDate now = LocalDate.now();
        String dtoPeriod = (period != null && !period.isBlank()) ? period : currentQuarter(now);
        PerformanceReviewDto dto = PerformanceReviewDto.builder()
                .employeeId(targetId)
                .reviewPeriod(dtoPeriod)
                .reviewYear(now.getYear())
                .score(BigDecimal.valueOf((technical + softSkills) / 20.0).setScale(2, java.math.RoundingMode.HALF_UP))
                .feedback(feedback)
                .build();
        Employee actor = findEmployee(actorId);
        ServiceResponse<PerformanceReviewDto> result =
                createPerformanceReview(dto, actor.getSystemRole(), actorId);
        if (!result.isSuccessful())
            throw new IllegalArgumentException(result.getMessage());
        return performanceReviewRepository.findByEmployee_IdAndReviewPeriodAndReviewYear(
                targetId, dtoPeriod, (short) now.getYear()).orElseThrow();
    }

    @Override
    public ServiceResponse<PerformanceReviewDto> createReview(PerformanceReviewDto dto, Long actorId) {
        Employee actor = findEmployee(actorId);
        if (dto.getReviewYear() == 0) dto.setReviewYear(LocalDate.now().getYear());
        if (dto.getReviewPeriod() == null || dto.getReviewPeriod().isBlank())
            dto.setReviewPeriod(currentQuarter(LocalDate.now()));
        return createPerformanceReview(dto, actor.getSystemRole(), actorId);
    }

    @Override
    @Transactional(readOnly = true)
    public List<PerformanceReview> getVisibleByPeriod(Long viewerId, String period) {
        if (viewerId == null) return performanceReviewRepository.findAll();
        Employee viewer = employeeRepository.findById(viewerId).orElse(null);
        if (viewer == null) return performanceReviewRepository.findAll();
        return getReviewList(viewer.getSystemRole(), viewerId);
    }

    @Override
    @Transactional(readOnly = true)
    public List<PerformanceReview> getPendingForHr(Long hrUserId) {
        return performanceReviewRepository.findAll();
    }

    @Override
    public void approveReview(Long hrUserId, Long reviewId) {
        log.info("approveReview called (no-op in current flow) | reviewId={}", reviewId);
    }

    @Override
    public void editAndFinalizeReview(Long hrUserId, Long reviewId,
                                       int technical, int softSkills, String feedback) {
        PerformanceReview review = performanceReviewRepository.findById(reviewId)
                .orElseThrow(() -> new EntityNotFoundException("Review not found: " + reviewId));
        BigDecimal avg = BigDecimal.valueOf((technical + softSkills) / 20.0)
                .setScale(2, java.math.RoundingMode.HALF_UP);
        review.setScore(avg.max(BigDecimal.ONE).min(BigDecimal.TEN));
        review.setNotes(feedback);
        performanceReviewRepository.save(review);
    }

private static String currentQuarter(LocalDate date) {
        int m = date.getMonthValue();
        if (m <= 3) return "Q1";
        if (m <= 6) return "Q2";
        if (m <= 9) return "Q3";
        return "Q4";
    }

    private BigDecimal resolveScore(PerformanceReviewDto dto) {
        if (dto.getScore() != null) return dto.getScore();
        if (dto.getOverallRating() != null) return dto.getOverallRating();
        if (dto.getTechnicalScore() > 0 || dto.getSoftSkillsScore() > 0)
            return BigDecimal.valueOf((dto.getTechnicalScore() + dto.getSoftSkillsScore()) / 20.0)
                    .setScale(2, java.math.RoundingMode.HALF_UP);
        return null;
    }

    private Employee findEmployee(Long id) {
        return employeeRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Employee not found: " + id));
    }

    private void sendNotification(Long recipientId, String message) {
        employeeRepository.findById(recipientId).ifPresent(recipient ->
                notificationRepository.save(ManagerNotification.builder()
                        .employee(recipient)
                        .message(message)
                        .build()));
    }

    private PerformanceReviewDto toDto(PerformanceReview r) {
        return PerformanceReviewDto.builder()
                .id(r.getId())
                .employeeId(r.getEmployee().getId())
                .employeeFullName(r.getEmployee().getFirstName() + " " + r.getEmployee().getLastName())
                .reviewerId(r.getReviewer().getId())
                .reviewerFullName(r.getReviewer().getFirstName() + " " + r.getReviewer().getLastName())
                .reviewPeriod(r.getReviewPeriod())
                .reviewYear(r.getReviewYear())
                .score(r.getScore())
                .overallRating(r.getScore())
                .technicalScore(r.getTechnicalScore())
                .softSkillsScore(r.getSoftSkillsScore())
                .notes(r.getNotes())
                .feedback(r.getNotes())
                .reviewDate(r.getReviewDate())
                .build();
    }
}
