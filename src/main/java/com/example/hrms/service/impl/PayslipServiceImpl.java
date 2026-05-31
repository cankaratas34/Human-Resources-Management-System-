package com.example.hrms.service.impl;

import com.example.hrms.common.dto.PaginationMeta;
import com.example.hrms.common.dto.ServiceResponse;
import com.example.hrms.dto.CreatePayslipForm;
import com.example.hrms.dto.PayrollSuggestionResponse;
import com.example.hrms.dto.PayslipDto;
import com.example.hrms.entity.AppSetting;
import com.example.hrms.entity.AuditLog;
import com.example.hrms.entity.Employee;
import com.example.hrms.entity.Payslip;
import com.example.hrms.entity.Role;
import com.example.hrms.entity.SalaryHistory;
import com.example.hrms.exception.BusinessException;
import com.example.hrms.repository.AppSettingRepository;
import com.example.hrms.repository.AuditLogRepository;
import com.example.hrms.repository.EmployeeRepository;
import com.example.hrms.repository.PayslipRepository;
import com.example.hrms.repository.PerformanceReviewRepository;
import com.example.hrms.repository.SalaryHistoryRepository;
import com.example.hrms.service.INotificationService;
import com.example.hrms.service.IPayslipService;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
public class PayslipServiceImpl implements IPayslipService {

    private final PayslipRepository payslipRepository;
    private final EmployeeRepository employeeRepository;
    private final AppSettingRepository appSettingRepository;
    private final SalaryHistoryRepository salaryHistoryRepository;
    private final PerformanceReviewRepository performanceReviewRepository;
    private final INotificationService notificationService;
    private final AuditLogRepository auditLogRepository;

    @Override
    @Transactional(readOnly = true)
    public ServiceResponse<PayslipDto> findPage(Pageable pageable, String keyword) {
        Specification<Payslip> spec = (root, q, cb) -> {
            if (keyword == null || keyword.isBlank()) return cb.conjunction();
            String like = "%" + keyword.toLowerCase() + "%";
            return cb.or(
                cb.like(cb.lower(root.get("employee").get("firstName")), like),
                cb.like(cb.lower(root.get("employee").get("lastName")), like)
            );
        };
        Page<Payslip> page = payslipRepository.findAll(spec, pageable);
        PaginationMeta meta = PaginationMeta.builder()
                .page(page.getNumber()).size(page.getSize())
                .totalElements(page.getTotalElements()).totalPages(page.getTotalPages())
                .build();
        return ServiceResponse.successList(page.map(this::toDto).getContent(), meta);
    }

    @Override
    @Transactional(readOnly = true)
    public ServiceResponse<PayslipDto> findPage(Pageable pageable, Long employeeId) {
        Specification<Payslip> spec = (root, q, cb) ->
                employeeId != null ? cb.equal(root.get("employee").get("id"), employeeId) : cb.conjunction();
        Page<Payslip> page = payslipRepository.findAll(spec, pageable);
        PaginationMeta meta = PaginationMeta.builder()
                .page(page.getNumber()).size(page.getSize())
                .totalElements(page.getTotalElements()).totalPages(page.getTotalPages())
                .build();
        return ServiceResponse.successList(page.map(this::toDto).getContent(), meta);
    }

    @Override
    @Transactional(readOnly = true)
    public ServiceResponse<PayslipDto> getById(Long id) {
        return payslipRepository.findById(id)
                .map(p -> ServiceResponse.successEntity(toDto(p)))
                .orElseGet(() -> ServiceResponse.failure("Bordro bulunamadı."));
    }

    @Override
    @Transactional
    public ServiceResponse<PayslipDto> create(PayslipDto dto) {
        Optional<Employee> empOpt = employeeRepository.findById(dto.getEmployeeId());
        if (empOpt.isEmpty()) return ServiceResponse.failure("Çalışan bulunamadı.");

        Employee emp = empOpt.get();

        if (!emp.isActive()) return ServiceResponse.failure("Pasif çalışan için bordro oluşturulamaz.");

        if (payslipRepository.existsByEmployeeIdAndPayPeriodYearAndPayPeriodMonth(
                dto.getEmployeeId(), dto.getPayPeriodYear(), dto.getPayPeriodMonth())) {
            return ServiceResponse.failure("Bu dönem için bordro zaten mevcut.");
        }

        if (dto.getPaymentDate() != null) {
            AppSetting paydaySetting = appSettingRepository.findById("global_payday").orElse(null);
            if (paydaySetting != null) {
                int payday = Integer.parseInt(paydaySetting.getValue().trim());
                if (dto.getPaymentDate().getDayOfMonth() != payday)
                    return ServiceResponse.failure(
                            "Tüm çalışanlar ayın " + payday + ". günü ödenmelidir. " +
                            "Girilen ödeme tarihi (" + dto.getPaymentDate() + ") bu kurala uymamaktadır.");
            }
        }

        BigDecimal bonus     = dto.getBonusAmount()     != null ? dto.getBonusAmount()     : BigDecimal.ZERO;
        BigDecimal deduction = dto.getDeductionAmount() != null ? dto.getDeductionAmount() : BigDecimal.ZERO;

        if (deduction.compareTo(bonus) > 0)
            return ServiceResponse.failure(
                    "Maaş Koruma Kuralı: Kesinti tutarı kazanılan prim tutarını aşamaz. " +
                    "Prim: " + bonus + " ₺, Kesinti: " + deduction + " ₺.");

        BigDecimal net = dto.getBasicSalary().add(bonus).subtract(deduction);
        if (net.compareTo(BigDecimal.ZERO) < 0)
            return ServiceResponse.failure(
                    "Net maaş negatif olamaz. Hesaplanan net maaş: " + net + " ₺.");

        Role jobRole = emp.getRole();
        if (jobRole != null) {
            if (jobRole.getMinSalary() != null
                    && dto.getBasicSalary().compareTo(jobRole.getMinSalary()) < 0)
                return ServiceResponse.failure(
                        "Temel maaş bu pozisyon için belirlenen minimum maaşın altındadır. " +
                        "Minimum: " + jobRole.getMinSalary() + " ₺.");
            if (jobRole.getMaxSalary() != null
                    && dto.getBasicSalary().compareTo(jobRole.getMaxSalary()) > 0)
                return ServiceResponse.failure(
                        "Temel maaş bu pozisyon için belirlenen maksimum maaşı aşmaktadır. " +
                        "Maksimum: " + jobRole.getMaxSalary() + " ₺.");
        }

        Payslip p = Payslip.builder()
                .employee(emp)
                .payPeriodYear(dto.getPayPeriodYear())
                .payPeriodMonth(dto.getPayPeriodMonth())
                .basicSalary(dto.getBasicSalary())
                .bonusAmount(bonus)
                .deductionAmount(deduction)
                .paymentDate(dto.getPaymentDate())
                .build();
        try {
            return ServiceResponse.successEntity(toDto(payslipRepository.save(p)));
        } catch (Exception e) {
            log.warn("Bordro kayıt hatası: {}", e.getMessage());
            return ServiceResponse.failure(e.getMessage());
        }
    }

    @Override
    @Transactional
    public ServiceResponse<PayslipDto> update(Long id, PayslipDto dto) {
        return payslipRepository.findById(id).map(p -> {
            p.setBasicSalary(dto.getBasicSalary());
            p.setBonusAmount(dto.getBonusAmount());
            p.setDeductionAmount(dto.getDeductionAmount());
            p.setPaymentDate(dto.getPaymentDate());
            try {
                return ServiceResponse.successEntity(toDto(payslipRepository.save(p)));
            } catch (Exception e) {
                return ServiceResponse.<PayslipDto>failure(e.getMessage());
            }
        }).orElseGet(() -> ServiceResponse.failure("Bordro bulunamadı."));
    }

    @Override
    @Transactional
    public ServiceResponse<PayslipDto> deleteById(Long id) {
        return payslipRepository.findById(id).map(p -> {
            payslipRepository.delete(p);
            return ServiceResponse.<PayslipDto>successMessage("Bordro silindi.");
        }).orElseGet(() -> ServiceResponse.failure("Bordro bulunamadı."));
    }

@Override
    @Transactional(readOnly = true)
    public List<Payslip> getList(String role, Long empId, Long filterEmpId) {
        if ("HR_ADMIN".equals(role)) {
            return filterEmpId != null
                    ? payslipRepository.findByEmployeeIdFetched(filterEmpId)
                    : payslipRepository.findAllFetched();
        }
        return payslipRepository.findByEmployeeIdFetched(empId);
    }

    @Override
    @Transactional(readOnly = true)
    public Payslip getSecureById(Long id, String role, Long empId) {
        Payslip p = payslipRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Bordro bulunamadı."));
        if (!"HR_ADMIN".equals(role) && !p.getEmployee().getId().equals(empId))
            throw new BusinessException("Bu bordroyu görüntüleme yetkiniz yok.");
        return p;
    }

    @Override
    @Transactional(readOnly = true)
    public List<SalaryHistory> getSalaryHistory(String role, Long empId, Long filterEmpId) {
        if ("HR_ADMIN".equals(role)) {
            return filterEmpId != null
                    ? salaryHistoryRepository.findTop20ByEmployeeIdWithEmployee(filterEmpId)
                    : salaryHistoryRepository.findTop20WithEmployee();
        }
        return salaryHistoryRepository.findTop20ByEmployeeIdWithEmployee(empId);
    }

    @Override
    @Transactional
    public void createFromForm(CreatePayslipForm form) {
        LocalDate today = LocalDate.now();
        short currentYear  = (short) today.getYear();
        byte  currentMonth = (byte) today.getMonthValue();

        Employee emp = employeeRepository.findById(form.getEmployeeId())
                .orElseThrow(() -> new EntityNotFoundException("Çalışan bulunamadı."));

        if (!emp.isActive())
            throw new BusinessException("Pasif çalışan için bordro oluşturulamaz.");
        if ("INTERN".equals(emp.getSystemRole()))
            throw new BusinessException("Stajyerlere bordro oluşturulamaz.");

        Role jobRole = emp.getRole();
        if (jobRole != null) {
            if (jobRole.getMinSalary() != null && form.getBasicSalary().compareTo(jobRole.getMinSalary()) < 0)
                throw new BusinessException(
                        "Temel maaş, " + jobRole.getTitle() +
                        " rolü için minimum maaşın (" + fmt(jobRole.getMinSalary()) + " ₺) altında olamaz.");
            if (jobRole.getMaxSalary() != null && form.getBasicSalary().compareTo(jobRole.getMaxSalary()) > 0)
                throw new BusinessException(
                        "Temel maaş, " + jobRole.getTitle() +
                        " rolü için maksimum maaşı (" + fmt(jobRole.getMaxSalary()) + " ₺) aşamaz.");
        }

        BigDecimal bonus     = form.getBonusAmount()     != null ? form.getBonusAmount()     : BigDecimal.ZERO;
        BigDecimal deduction = form.getDeductionAmount() != null ? form.getDeductionAmount() : BigDecimal.ZERO;

        if (deduction.compareTo(bonus) > 0) deduction = bonus;

        BigDecimal net = form.getBasicSalary().add(bonus).subtract(deduction);
        if (net.compareTo(BigDecimal.ZERO) < 0)
            throw new BusinessException("Net maaş negatif olamaz.");

        if (payslipRepository.existsByEmployeeIdAndPayPeriodYearAndPayPeriodMonth(
                form.getEmployeeId(), currentYear, currentMonth))
            throw new BusinessException(
                    "Bu dönem için zaten bir bordro oluşturulmuş: " +
                    emp.getFirstName() + " " + emp.getLastName());

        int payday = getGlobalPayday();
        int lastDay = today.withDayOfMonth(1).plusMonths(1).minusDays(1).getDayOfMonth();
        LocalDate paymentDate = LocalDate.of(currentYear, currentMonth, Math.min(payday, lastDay));

        Payslip p = Payslip.builder()
                .employee(emp)
                .payPeriodYear(currentYear)
                .payPeriodMonth(currentMonth)
                .basicSalary(form.getBasicSalary())
                .bonusAmount(bonus)
                .deductionAmount(deduction)
                .paymentDate(paymentDate)
                .build();
        payslipRepository.save(p);

        String periodLabel = LocalDate.of(currentYear, currentMonth, 1)
                .format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.forLanguageTag("tr")));
        notificationService.send(form.getEmployeeId(),
                periodLabel + " dönemine ait bordronuz oluşturuldu. Net maaş: " +
                fmt(net) + " ₺. Ödeme tarihi: " +
                paymentDate.format(DateTimeFormatter.ofPattern("dd.MM.yyyy")));

        auditLogRepository.save(AuditLog.builder()
                .actionType("INSERT").tableName("payslips")
                .message("Bordro: Çalışan #" + form.getEmployeeId() +
                         " | " + currentYear + "/" + String.format("%02d", currentMonth) +
                         " | Net: " + fmt(net) + " ₺")
                .build());
        log.info("Bordro oluşturuldu | empId={}, dönem={}/{}, net={}", form.getEmployeeId(), currentYear, currentMonth, net);
    }

    @Override
    @Transactional(readOnly = true)
    public PayrollSuggestionResponse getSuggestion(Long employeeId) {
        Employee emp = employeeRepository.findById(employeeId)
                .orElseThrow(() -> new EntityNotFoundException("Çalışan bulunamadı."));

        Role jobRole = emp.getRole();
        BigDecimal minSalary = jobRole != null && jobRole.getMinSalary() != null
                ? jobRole.getMinSalary() : BigDecimal.ZERO;
        BigDecimal maxSalary = jobRole != null && jobRole.getMaxSalary() != null
                ? jobRole.getMaxSalary() : new BigDecimal("9999999");

        BigDecimal salary = getLastSalary(employeeId);
        if (salary.compareTo(BigDecimal.ZERO) == 0 && minSalary.compareTo(BigDecimal.ZERO) > 0)
            salary = minSalary;

        String sysRole = emp.getSystemRole();
        BigDecimal rolePct = switch (sysRole != null ? sysRole : "") {
            case "HR_ADMIN"                    -> new BigDecimal("0.20");
            case "HR_MANAGER", "MANAGER"       -> new BigDecimal("0.15");
            default                            -> new BigDecimal("0.10");
        };

        BigDecimal lastScore = performanceReviewRepository
                .findTopByEmployee_IdOrderByReviewYearDescReviewPeriodDesc(employeeId)
                .map(pr -> pr.getScore())
                .orElse(BigDecimal.ZERO);

        BigDecimal scoreMultiplier = lastScore.compareTo(BigDecimal.ZERO) > 0
                ? lastScore.divide(BigDecimal.TEN, 4, RoundingMode.HALF_UP)
                : new BigDecimal("0.70");

        BigDecimal bonus = salary.multiply(rolePct)
                .multiply(scoreMultiplier)
                .setScale(2, RoundingMode.HALF_UP);

        BigDecimal deduction = salary.multiply(new BigDecimal("0.20"))
                .setScale(2, RoundingMode.HALF_UP);

        if (bonus.compareTo(deduction) < 0) bonus = deduction;

        BigDecimal net = salary.add(bonus).subtract(deduction);
        if (minSalary.compareTo(BigDecimal.ZERO) > 0 && net.compareTo(minSalary) < 0)
            bonus = bonus.add(minSalary.subtract(net)).setScale(2, RoundingMode.HALF_UP);

        return new PayrollSuggestionResponse(salary, bonus, deduction, minSalary, maxSalary, lastScore);
    }

    @Override
    @Transactional(readOnly = true)
    public int getGlobalPayday() {
        return Integer.parseInt(
                appSettingRepository.findById("global_payday")
                        .map(AppSetting::getValue)
                        .orElse("30"));
    }

    private BigDecimal getLastSalary(Long employeeId) {
        Optional<BigDecimal> fromHistory = salaryHistoryRepository
                .findTopByEmployee_IdOrderByEffectiveDateDesc(employeeId)
                .map(SalaryHistory::getNewSalary);
        if (fromHistory.isPresent() && fromHistory.get().compareTo(BigDecimal.ZERO) > 0)
            return fromHistory.get();
        return payslipRepository
                .findTopByEmployee_IdOrderByPayPeriodYearDescPayPeriodMonthDesc(employeeId)
                .map(Payslip::getBasicSalary)
                .orElse(BigDecimal.ZERO);
    }

    private String fmt(BigDecimal amount) {
        return String.format("%,.2f", amount);
    }

    private PayslipDto toDto(Payslip p) {
        return PayslipDto.builder()
                .id(p.getId())
                .employeeId(p.getEmployee().getId())
                .employeeName(p.getEmployee().getFirstName() + " " + p.getEmployee().getLastName())
                .payPeriodYear(p.getPayPeriodYear())
                .payPeriodMonth(p.getPayPeriodMonth())
                .basicSalary(p.getBasicSalary())
                .bonusAmount(p.getBonusAmount())
                .deductionAmount(p.getDeductionAmount())
                .netSalary(p.getNetSalary())
                .paymentDate(p.getPaymentDate())
                .build();
    }
}
