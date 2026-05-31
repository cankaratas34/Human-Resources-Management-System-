package com.example.hrms.service.impl;

import com.example.hrms.dto.PayrollResponse;
import com.example.hrms.entity.Employee;
import com.example.hrms.repository.AttendanceRepository;
import com.example.hrms.repository.EmployeeRepository;
import com.example.hrms.repository.ExpenseRepository;
import com.example.hrms.repository.LeaveRequestRepository;
import com.example.hrms.service.IPayrollService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

@Service
@RequiredArgsConstructor
public class PayrollServiceImpl implements IPayrollService {

    private final EmployeeRepository employeeRepository;
    private final AttendanceRepository attendanceRepository;
    private final LeaveRequestRepository leaveRequestRepository;
    private final ExpenseRepository expenseRepository;

    @Override
    public List<PayrollResponse> calculateMonthlyPayroll(int month, int year) {
        YearMonth ym = YearMonth.of(year, month);
        LocalDate firstDay = ym.atDay(1);
        LocalDate lastDay = ym.atEndOfMonth();
        int totalWorkDays = countWorkDays(ym);

        return employeeRepository.findByActiveTrueOrderByLastNameAscFirstNameAsc().stream()
                .map(emp -> buildPayroll(emp, month, year, firstDay, lastDay, totalWorkDays))
                .toList();
    }

    private PayrollResponse buildPayroll(Employee emp, int month, int year,
                                         LocalDate firstDay, LocalDate lastDay, int totalWorkDays) {
        BigDecimal baseSalary = emp.getBaseSalary() != null ? emp.getBaseSalary() : BigDecimal.ZERO;

        int presentDays = attendanceRepository.countByEmployeeStatusMonth(emp.getId(), "present", month, year);
        int absentDays = attendanceRepository.countByEmployeeStatusMonth(emp.getId(), "absent", month, year);
        int unpaidLeaveDays = leaveRequestRepository.sumUnpaidLeaveDaysInMonth(emp.getId(), firstDay, lastDay);

        BigDecimal approvedExpenses = expenseRepository.sumApprovedExpensesInMonth(emp.getId(), month, year);
        if (approvedExpenses == null) approvedExpenses = BigDecimal.ZERO;

        BigDecimal dailyRate = totalWorkDays > 0
                ? baseSalary.divide(BigDecimal.valueOf(totalWorkDays), 4, RoundingMode.HALF_UP)
                : BigDecimal.ZERO;

        BigDecimal deduction = dailyRate.multiply(
                BigDecimal.valueOf((long) absentDays + unpaidLeaveDays)
        ).setScale(2, RoundingMode.HALF_UP);

        BigDecimal netPayout = baseSalary.subtract(deduction).add(approvedExpenses)
                .setScale(2, RoundingMode.HALF_UP);

        String deptName = emp.getDepartment() != null ? emp.getDepartment().getName() : "—";

        return PayrollResponse.builder()
                .employeeId(emp.getId())
                .fullName(emp.getFirstName() + " " + emp.getLastName())
                .department(deptName)
                .month(month)
                .year(year)
                .baseSalary(baseSalary.setScale(2, RoundingMode.HALF_UP))
                .totalWorkDays(totalWorkDays)
                .presentDays(presentDays)
                .absentDays(absentDays)
                .unpaidLeaveDays(unpaidLeaveDays)
                .dailyRate(dailyRate.setScale(2, RoundingMode.HALF_UP))
                .deduction(deduction)
                .approvedExpenses(approvedExpenses.setScale(2, RoundingMode.HALF_UP))
                .netPayout(netPayout)
                .build();
    }

    private int countWorkDays(YearMonth ym) {
        int count = 0;
        for (int day = 1; day <= ym.lengthOfMonth(); day++) {
            DayOfWeek dow = LocalDate.of(ym.getYear(), ym.getMonth(), day).getDayOfWeek();
            if (dow != DayOfWeek.SATURDAY && dow != DayOfWeek.SUNDAY) {
                count++;
            }
        }
        return count;
    }
}
