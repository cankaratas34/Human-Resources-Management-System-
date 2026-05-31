package com.example.hrms.service.impl;

import com.example.hrms.common.dto.PaginationMeta;
import com.example.hrms.common.dto.ServiceResponse;
import com.example.hrms.dto.AttendanceDto;
import com.example.hrms.entity.Attendance;
import com.example.hrms.entity.Employee;
import com.example.hrms.repository.AttendanceRepository;
import com.example.hrms.repository.EmployeeRepository;
import com.example.hrms.service.IAttendanceService;
import com.example.hrms.specification.AttendanceSpecification;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Slf4j
@Service
@Transactional
@RequiredArgsConstructor
public class AttendanceServiceImpl implements IAttendanceService {

    private final AttendanceRepository attendanceRepository;
    private final EmployeeRepository employeeRepository;

    @Override
    public Attendance checkIn(Long employeeId, String entryType) {
        Employee employee = employeeRepository.findById(employeeId)
                .orElseThrow(() -> new EntityNotFoundException("Çalışan bulunamadı: " + employeeId));
        LocalDate today = LocalDate.now();
        Optional<Attendance> existing = attendanceRepository.findByEmployeeIdAndWorkDate(employeeId, today);
        if (existing.isPresent()) {
            log.info("Çalışan bugün zaten giriş yapmış | çalışanId={}", employeeId);
            return existing.get();
        }
        LocalDateTime now = LocalDateTime.now();
        String status = now.toLocalTime().isAfter(java.time.LocalTime.of(8, 0)) ? "late" : "present";
        Attendance attendance = Attendance.builder()
                .employee(employee)
                .workDate(today)
                .clockIn(now)
                .status(status)
                .build();
        log.info("Giriş kaydediliyor | çalışanId={}, durum={}", employeeId, status);
        return attendanceRepository.save(attendance);
    }

    @Override
    public Attendance checkOut(Long employeeId) {
        LocalDate today = LocalDate.now();
        Attendance attendance = attendanceRepository.findByEmployeeIdAndWorkDate(employeeId, today)
                .orElseThrow(() -> new EntityNotFoundException("Bugün giriş kaydı bulunamadı: " + employeeId));
        attendance.setClockOut(LocalDateTime.now());
        log.info("Çıkış kaydediliyor | çalışanId={}", employeeId);
        return attendanceRepository.save(attendance);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Attendance> getTodayAttendance(Long employeeId) {
        return attendanceRepository.findByEmployeeIdAndWorkDate(employeeId, LocalDate.now());
    }

    @Override
    @Transactional(readOnly = true)
    public List<Attendance> getByEmployee(Long employeeId) {
        return attendanceRepository.findByEmployeeIdOrderByWorkDateDesc(employeeId);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Attendance> getRecent() {
        return attendanceRepository.findAllByOrderByWorkDateDesc();
    }

    @Override
    public String calculateWorkedHours(Attendance attendance) {
        if (attendance.getClockIn() == null || attendance.getClockOut() == null) {
            return "-";
        }
        long minutes = Duration.between(attendance.getClockIn(), attendance.getClockOut()).toMinutes();
        if (minutes < 0) {
            return "-";
        }
        return String.format("%dh %02dm", minutes / 60, minutes % 60);
    }

    @Override
    @Transactional(readOnly = true)
    public ServiceResponse<AttendanceDto> findPage(LocalDate date, String keyword, Pageable pageable) {
        log.info("Devam sayfalı liste | tarih={}, anahtar={}, sayfa={}", date, keyword, pageable.getPageNumber());
        Specification<Attendance> spec = AttendanceSpecification.forPage(date, keyword);
        Page<Attendance> pg = attendanceRepository.findAll(spec, pageable);
        PaginationMeta meta = PaginationMeta.builder()
                .page(pg.getNumber()).size(pg.getSize())
                .totalElements(pg.getTotalElements()).totalPages(pg.getTotalPages())
                .build();
        return ServiceResponse.successList(pg.map(this::toDto).getContent(), meta);
    }

    private AttendanceDto toDto(Attendance a) {
        return AttendanceDto.builder()
                .id(a.getId())
                .employeeId(a.getEmployee().getId())
                .employeeFullName(a.getEmployee().getFirstName() + " " + a.getEmployee().getLastName())
                .workDate(a.getWorkDate())
                .checkIn(a.getClockIn() != null ? a.getClockIn().toLocalTime() : null)
                .checkOut(a.getClockOut() != null ? a.getClockOut().toLocalTime() : null)
                .status(a.getStatus())
                .build();
    }
}
