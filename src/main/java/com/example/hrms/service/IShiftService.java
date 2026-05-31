package com.example.hrms.service;

import com.example.hrms.common.dto.ServiceResponse;
import com.example.hrms.dto.AssignShiftForm;
import com.example.hrms.dto.CreateShiftForm;
import com.example.hrms.dto.ShiftAssignmentDto;
import com.example.hrms.dto.ShiftDto;
import com.example.hrms.entity.Shift;
import com.example.hrms.entity.ShiftAssignment;
import org.springframework.data.domain.Pageable;

import java.time.LocalDate;
import java.util.List;

public interface IShiftService {

    Shift save(Shift shift);

    List<Shift> getAll();

    List<Shift> getActive();

    ShiftAssignment assign(Long employeeId, Long shiftId, LocalDate from);

    ShiftAssignment getCurrentAssignment(Long employeeId, LocalDate onDate);

    List<ShiftAssignment> getAssignmentsForEmployee(Long employeeId);

    void removeAssignment(Long assignmentId);

    ServiceResponse<ShiftDto> findPage(String keyword, String workType, Boolean active, Pageable pageable);

    ServiceResponse<ShiftDto> createShift(ShiftDto dto);

    ServiceResponse<ShiftDto> updateShift(Long id, ShiftDto dto);

    ServiceResponse<ShiftDto> toggleActive(Long id);

    ServiceResponse<ShiftAssignmentDto> getShiftAssignments(Long shiftId);

    ServiceResponse<ShiftAssignmentDto> assignToShift(Long shiftId, ShiftAssignmentDto dto);

    ServiceResponse<ShiftAssignmentDto> removeShiftAssignment(Long assignmentId);

List<Shift> getActiveOrderedByTime();

    List<ShiftAssignment> getAssignmentsByRole(String role, Long empId, Long deptId);

    void createShiftFromForm(CreateShiftForm form);

    void assignShiftFromForm(AssignShiftForm form);
}
