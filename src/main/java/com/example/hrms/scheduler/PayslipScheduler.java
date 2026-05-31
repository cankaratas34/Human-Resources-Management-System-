package com.example.hrms.scheduler;

import com.example.hrms.dto.CreatePayslipForm;
import com.example.hrms.dto.PayrollSuggestionResponse;
import com.example.hrms.entity.AuditLog;
import com.example.hrms.entity.Employee;
import com.example.hrms.exception.BusinessException;
import com.example.hrms.repository.AuditLogRepository;
import com.example.hrms.repository.EmployeeRepository;
import com.example.hrms.service.IPayslipService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class PayslipScheduler {

    private final IPayslipService payslipService;
    private final EmployeeRepository employeeRepository;
    private final AuditLogRepository auditLogRepository;

    @Scheduled(cron = "0 5 0 * * *")
    public void autoCreateMonthlyPayslips() {
        LocalDate today = LocalDate.now();
        int payday = payslipService.getGlobalPayday();
        int lastDay = today.withDayOfMonth(1).plusMonths(1).minusDays(1).getDayOfMonth();

        if (today.getDayOfMonth() != Math.min(payday, lastDay)) {
            return;
        }

        log.info("Otomatik bordro başlatıldı | Dönem: {}/{}", today.getYear(), today.getMonthValue());

        List<Employee> employees = employeeRepository.findAll().stream()
                .filter(Employee::isActive)
                .filter(e -> {
                    String role = e.getSystemRole();
                    return !"INTERN".equals(role) && !"HR_ADMIN".equals(role);
                })
                .toList();

        int success = 0;
        int skipped = 0;

        for (Employee emp : employees) {
            try {
                PayrollSuggestionResponse suggestion = payslipService.getSuggestion(emp.getId());
                if (suggestion.getSalary() == null || suggestion.getSalary().signum() == 0) {
                    log.warn("Maaş tanımsız, atlandı | empId={}", emp.getId());
                    skipped++;
                    continue;
                }

                CreatePayslipForm form = new CreatePayslipForm();
                form.setEmployeeId(emp.getId());
                form.setBasicSalary(suggestion.getSalary());
                form.setBonusAmount(suggestion.getBonus());
                form.setDeductionAmount(suggestion.getDeduction());

                payslipService.createFromForm(form);
                success++;
            } catch (BusinessException e) {
                log.warn("Bordro atlandı | empId={} | sebep={}", emp.getId(), e.getMessage());
                skipped++;
            } catch (Exception e) {
                log.error("Bordro hatası | empId={}", emp.getId(), e);
                skipped++;
            }
        }

        auditLogRepository.save(AuditLog.builder()
                .actionType("AUTO_INSERT")
                .tableName("payslips")
                .message("Otomatik bordro: " + success + " oluşturuldu, " + skipped + " atlandı | Dönem: "
                        + today.getYear() + "/" + String.format("%02d", today.getMonthValue()))
                .build());

        log.info("Otomatik bordro tamamlandı | {} oluşturuldu, {} atlandı", success, skipped);
    }
}
