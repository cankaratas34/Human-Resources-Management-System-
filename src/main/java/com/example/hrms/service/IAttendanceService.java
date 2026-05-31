package com.example.hrms.service;

import com.example.hrms.common.dto.ServiceResponse;
import com.example.hrms.dto.AttendanceDto;
import com.example.hrms.entity.Attendance;
import org.springframework.data.domain.Pageable;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface IAttendanceService {

    Attendance checkIn(Long employeeId, String entryType);

    Attendance checkOut(Long employeeId);

    Optional<Attendance> getTodayAttendance(Long employeeId);

    List<Attendance> getByEmployee(Long employeeId);

    List<Attendance> getRecent();

    String calculateWorkedHours(Attendance attendance);

    ServiceResponse<AttendanceDto> findPage(LocalDate date, String keyword, Pageable pageable);
}
