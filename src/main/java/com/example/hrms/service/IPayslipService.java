package com.example.hrms.service;

import com.example.hrms.common.dto.ServiceResponse;
import com.example.hrms.dto.CreatePayslipForm;
import com.example.hrms.dto.PayrollSuggestionResponse;
import com.example.hrms.dto.PayslipDto;
import com.example.hrms.entity.Payslip;
import com.example.hrms.entity.SalaryHistory;
import org.springframework.data.domain.Pageable;

import java.util.List;

public interface IPayslipService {
    ServiceResponse<PayslipDto> findPage(Pageable pageable, Long employeeId);
    ServiceResponse<PayslipDto> findPage(Pageable pageable, String keyword);
    ServiceResponse<PayslipDto> getById(Long id);
    ServiceResponse<PayslipDto> create(PayslipDto dto);
    ServiceResponse<PayslipDto> update(Long id, PayslipDto dto);
    ServiceResponse<PayslipDto> deleteById(Long id);

List<Payslip> getList(String role, Long empId, Long filterEmpId);

    Payslip getSecureById(Long id, String role, Long empId);

    List<SalaryHistory> getSalaryHistory(String role, Long empId, Long filterEmpId);

    void createFromForm(CreatePayslipForm form);

    PayrollSuggestionResponse getSuggestion(Long employeeId);

    int getGlobalPayday();
}
