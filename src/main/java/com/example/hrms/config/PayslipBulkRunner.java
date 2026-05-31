package com.example.hrms.config;

import com.example.hrms.entity.Employee;
import com.example.hrms.entity.Payslip;
import com.example.hrms.entity.Role;
import com.example.hrms.repository.EmployeeRepository;
import com.example.hrms.repository.PayslipRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.List;

@Slf4j
@Component
@Order(2)
@RequiredArgsConstructor
@ConditionalOnProperty(name = "app.init.bulk-payslips", havingValue = "true")
public class PayslipBulkRunner implements CommandLineRunner {

    private final EmployeeRepository employeeRepository;
    private final PayslipRepository payslipRepository;

    private static final short YEAR   = 2026;
    private static final byte[] MONTHS = {3, 4};

    @Override
    @Transactional
    public void run(String... args) {
        List<Employee> employees = employeeRepository.findByActiveTrueOrderByLastNameAscFirstNameAsc();
        int created = 0;

        for (Employee emp : employees) {
            String sysRole = emp.getSystemRole();
            if ("INTERN".equals(sysRole) || "HR_ADMIN".equals(sysRole)) continue;

            BigDecimal basicSalary = resolveBasicSalary(emp);
            if (basicSalary.compareTo(BigDecimal.ZERO) == 0) continue;

            for (byte month : MONTHS) {
                if (payslipRepository.existsByEmployeeIdAndPayPeriodYearAndPayPeriodMonth(
                        emp.getId(), YEAR, month)) continue;

                BigDecimal bonus     = calculateBonus(emp, basicSalary);
                BigDecimal deduction = basicSalary.multiply(new BigDecimal("0.20"))
                        .setScale(2, RoundingMode.HALF_UP);
                if (deduction.compareTo(bonus) > 0) deduction = bonus;

                LocalDate paymentDate = LocalDate.of(YEAR, month, 30);

                payslipRepository.save(Payslip.builder()
                        .employee(emp)
                        .payPeriodYear(YEAR)
                        .payPeriodMonth(month)
                        .basicSalary(basicSalary)
                        .bonusAmount(bonus)
                        .deductionAmount(deduction)
                        .paymentDate(paymentDate)
                        .build());
                created++;
            }
        }

        log.info("[Init] {} bordro oluşturuldu (Mart ve Nisan 2026).", created);
    }

    private BigDecimal resolveBasicSalary(Employee emp) {
        if (emp.getBaseSalary() != null && emp.getBaseSalary().compareTo(BigDecimal.ZERO) > 0)
            return emp.getBaseSalary();
        Role role = emp.getRole();
        if (role != null && role.getMinSalary() != null && role.getMaxSalary() != null)
            return role.getMinSalary().add(role.getMaxSalary())
                    .divide(BigDecimal.valueOf(2), 2, RoundingMode.HALF_UP);
        return BigDecimal.ZERO;
    }

    private BigDecimal calculateBonus(Employee emp, BigDecimal basicSalary) {
        String sysRole = emp.getSystemRole() != null ? emp.getSystemRole() : "";
        BigDecimal pct = switch (sysRole != null ? sysRole : "") {
            case "HR_ADMIN"                  -> new BigDecimal("0.20");
            case "MANAGER", "HR_MANAGER"     -> new BigDecimal("0.15");
            default                          -> new BigDecimal("0.10");
        };
        return basicSalary.multiply(pct).setScale(2, RoundingMode.HALF_UP);
    }
}
