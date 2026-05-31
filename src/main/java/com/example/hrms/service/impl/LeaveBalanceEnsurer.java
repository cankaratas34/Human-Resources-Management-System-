package com.example.hrms.service.impl;

import com.example.hrms.entity.Employee;
import com.example.hrms.entity.LeaveBalance;
import com.example.hrms.repository.LeaveBalanceRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

@Service
@RequiredArgsConstructor
public class LeaveBalanceEnsurer {

    private final LeaveBalanceRepository leaveBalanceRepository;

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void ensureTurkishBalance(Employee emp, String leaveTypeShort,
                                     String balanceKey, short year) {
        LeaveBalance turkish = leaveBalanceRepository
                .findByEmployeeIdAndLeaveTypeAndYear(emp.getId(), leaveTypeShort, year)
                .orElse(null);

        LeaveBalance eng = leaveBalanceRepository
                .findByEmployeeIdAndLeaveTypeAndYear(emp.getId(), balanceKey, year)
                .orElse(null);

        if (turkish == null) {
            int defaultDays = switch (leaveTypeShort) {
                case "Yıllık"   -> 14;
                case "Hastalık" -> 10;
                default         -> 5;
            };
            BigDecimal totalEnt = eng != null ? eng.getTotalEntitlement() : BigDecimal.valueOf(defaultDays);
            BigDecimal usedDays = eng != null ? eng.getUsedDays()         : BigDecimal.ZERO;

            leaveBalanceRepository.save(LeaveBalance.builder()
                    .employee(emp).leaveType(leaveTypeShort).year(year)
                    .totalEntitlement(totalEnt).usedDays(usedDays)
                    .build());
        }

        if (eng != null) {
            leaveBalanceRepository.delete(eng);
        }
    }
}
