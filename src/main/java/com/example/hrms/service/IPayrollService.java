package com.example.hrms.service;

import com.example.hrms.dto.PayrollResponse;

import java.util.List;

public interface IPayrollService {

    List<PayrollResponse> calculateMonthlyPayroll(int month, int year);
}
