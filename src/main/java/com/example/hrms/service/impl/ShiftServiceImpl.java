package com.example.hrms.service.impl;

import com.example.hrms.common.dto.PaginationMeta;
import com.example.hrms.common.dto.ServiceResponse;
import com.example.hrms.dto.AssignShiftForm;
import com.example.hrms.dto.CreateShiftForm;
import com.example.hrms.dto.ShiftAssignmentDto;
import com.example.hrms.dto.ShiftDto;
import com.example.hrms.entity.AuditLog;
import com.example.hrms.entity.Employee;
import com.example.hrms.entity.Shift;
import com.example.hrms.entity.ShiftAssignment;
import com.example.hrms.exception.BusinessException;
import com.example.hrms.repository.AuditLogRepository;
import com.example.hrms.repository.EmployeeRepository;
import com.example.hrms.repository.LeaveRequestRepository;
import com.example.hrms.repository.ShiftAssignmentRepository;
import com.example.hrms.repository.ShiftRepository;
import com.example.hrms.service.IShiftService;
import com.example.hrms.specification.ShiftSpecification;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Slf4j
@Service
@Transactional
@RequiredArgsConstructor
public class ShiftServiceImpl implements IShiftService {

    private final ShiftRepository shiftRepository;
    private final ShiftAssignmentRepository shiftAssignmentRepository;
    private final EmployeeRepository employeeRepository;
    private final LeaveRequestRepository leaveRequestRepository;
    private final AuditLogRepository auditLogRepository;

    @Override
    public Shift save(Shift shift) {
        log.info("Vardiya kaydediliyor: {}", shift.getName());
        return shiftRepository.save(shift);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Shift> getAll() {
        return shiftRepository.findAll();
    }

    @Override
    @Transactional(readOnly = true)
    public List<Shift> getActive() {
        return shiftRepository.findByActiveTrue();
    }

    @Override
    public ShiftAssignment assign(Long employeeId, Long shiftId, LocalDate from) {
        Employee employee = employeeRepository.findById(employeeId)
                .orElseThrow(() -> new EntityNotFoundException("Çalışan bulunamadı: " + employeeId));
        Shift shift = shiftRepository.findById(shiftId)
                .orElseThrow(() -> new EntityNotFoundException("Vardiya bulunamadı: " + shiftId));
        ShiftAssignment assignment = ShiftAssignment.builder()
                .employee(employee)
                .shift(shift)
                .shiftDate(from != null ? from : LocalDate.now())
                .build();
        log.info("Vardiya ataması yapılıyor | çalışan={}, vardiya={}, başlangıç={}", employeeId, shiftId, from);
        return shiftAssignmentRepository.save(assignment);
    }

    @Override
    @Transactional(readOnly = true)
    public ShiftAssignment getCurrentAssignment(Long employeeId, LocalDate onDate) {
        return shiftAssignmentRepository.findByEmployee_IdAndShiftDate(employeeId, onDate).orElse(null);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ShiftAssignment> getAssignmentsForEmployee(Long employeeId) {
        return shiftAssignmentRepository.findByEmployeeId(employeeId);
    }

    @Override
    public void removeAssignment(Long assignmentId) {
        log.info("Vardiya ataması siliniyor: {}", assignmentId);
        shiftAssignmentRepository.deleteById(assignmentId);
    }

    @Override
    @Transactional(readOnly = true)
    public ServiceResponse<ShiftDto> findPage(String keyword, String workType, Boolean active, Pageable pageable) {
        Specification<Shift> spec = ShiftSpecification.forPage(keyword, workType, active);
        Page<Shift> pg = shiftRepository.findAll(spec, pageable);
        PaginationMeta meta = PaginationMeta.builder()
                .page(pg.getNumber()).size(pg.getSize())
                .totalElements(pg.getTotalElements()).totalPages(pg.getTotalPages()).build();
        return ServiceResponse.successList(pg.map(this::toDto).getContent(), meta);
    }

    @Override
    public ServiceResponse<ShiftDto> createShift(ShiftDto dto) {
        Shift shift = Shift.builder()
                .name(dto.getName())
                .startTime(dto.getStartTime())
                .endTime(dto.getEndTime())
                .workingModel(dto.getWorkType() != null ? dto.getWorkType() : "OFFICE")
                .active(true)
                .build();
        Shift saved = shiftRepository.save(shift);
        log.info("Yeni vardiya oluşturuldu: {}", saved.getName());
        return ServiceResponse.successEntity(toDto(saved));
    }

    @Override
    public ServiceResponse<ShiftDto> updateShift(Long id, ShiftDto dto) {
        Shift shift = shiftRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Vardiya bulunamadı: " + id));
        shift.setName(dto.getName());
        shift.setStartTime(dto.getStartTime());
        shift.setEndTime(dto.getEndTime());
        if (dto.getWorkType() != null) shift.setWorkingModel(dto.getWorkType());
        Shift saved = shiftRepository.save(shift);
        log.info("Vardiya güncellendi | id={}", id);
        return ServiceResponse.successEntity(toDto(saved));
    }

    @Override
    public ServiceResponse<ShiftDto> toggleActive(Long id) {
        Shift shift = shiftRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Vardiya bulunamadı: " + id));
        shift.setActive(!shift.isActive());
        Shift saved = shiftRepository.save(shift);
        log.info("Vardiya durumu değiştirildi | id={}, aktif={}", id, saved.isActive());
        return ServiceResponse.successEntity(toDto(saved));
    }

    @Override
    @Transactional(readOnly = true)
    public ServiceResponse<ShiftAssignmentDto> getShiftAssignments(Long shiftId) {
        List<ShiftAssignmentDto> list = shiftAssignmentRepository.findByShiftId(shiftId)
                .stream().map(this::toAssignmentDto).toList();
        return ServiceResponse.successList(list);
    }

    @Override
    public ServiceResponse<ShiftAssignmentDto> assignToShift(Long shiftId, ShiftAssignmentDto dto) {
        ShiftAssignment sa = assign(dto.getEmployeeId(), shiftId, dto.getEffectiveFrom() != null ? dto.getEffectiveFrom() : LocalDate.now());
        return ServiceResponse.successEntity(toAssignmentDto(sa));
    }

    @Override
    public ServiceResponse<ShiftAssignmentDto> removeShiftAssignment(Long assignmentId) {
        removeAssignment(assignmentId);
        return ServiceResponse.successMessage("Atama kaldırıldı.");
    }

@Override
    @Transactional(readOnly = true)
    public List<Shift> getActiveOrderedByTime() {
        return shiftRepository.findByActiveTrueOrderByStartTimeAscNameAsc();
    }

    @Override
    @Transactional(readOnly = true)
    public List<ShiftAssignment> getAssignmentsByRole(String role, Long empId, Long deptId) {
        LocalDate today = LocalDate.now();
        return switch (role) {
            case "HR_ADMIN" -> shiftAssignmentRepository.findAllUpcoming(today);
            case "MANAGER"  -> shiftAssignmentRepository.findByDepartmentUpcoming(deptId, today);
            default         -> shiftAssignmentRepository.findByEmployeeUpcoming(empId, today);
        };
    }

    @Override
    public void createShiftFromForm(CreateShiftForm form) {
        if (shiftRepository.existsByName(form.getName()))
            throw new BusinessException("'" + form.getName() + "' adında bir vardiya zaten mevcut.");

        Shift shift = Shift.builder()
                .name(form.getName())
                .startTime(form.getStartTime())
                .endTime(form.getEndTime())
                .workingModel("REMOTE")
                .active(true)
                .build();
        shiftRepository.save(shift);

        auditLogRepository.save(AuditLog.builder()
                .actionType("INSERT").tableName("shifts")
                .message("Yeni vardiya tanımı: " + form.getName())
                .build());
        log.info("Yeni vardiya oluşturuldu: {}", form.getName());
    }

    @Override
    public void assignShiftFromForm(AssignShiftForm form) {
        LocalDate today = LocalDate.now();

        if (form.getShiftDate().isBefore(today))
            throw new BusinessException("Geçmiş tarihe vardiya ataması yapılamaz.");

        DayOfWeek dow = form.getShiftDate().getDayOfWeek();
        if (dow != DayOfWeek.SATURDAY && dow != DayOfWeek.SUNDAY)
            throw new BusinessException("Vardiya ataması yalnızca hafta sonlarına (Cumartesi veya Pazar) yapılabilir.");

        if (form.getShiftDate().equals(today)) {
            Shift shift = shiftRepository.findById(form.getShiftId())
                    .orElseThrow(() -> new EntityNotFoundException("Vardiya bulunamadı."));
            if (LocalTime.now().isAfter(shift.getStartTime()))
                throw new BusinessException(
                        "'" + shift.getName() + "' vardiyasının başlangıç saati (" +
                        shift.getStartTime().format(DateTimeFormatter.ofPattern("HH:mm")) +
                        ") bugün için geçti. Atama yapılamaz.");
        }

        Employee emp = employeeRepository.findById(form.getEmployeeId())
                .orElseThrow(() -> new EntityNotFoundException("Çalışan bulunamadı."));
        if (!emp.isActive())
            throw new BusinessException("Pasif çalışana vardiya ataması yapılamaz.");

        if ("INTERN".equals(emp.getSystemRole()))
            throw new BusinessException("Stajyerlere vardiya ataması yapılamaz.");

        boolean onLeave = leaveRequestRepository
                .countByEmployeeIdAndStatusAndDateRange(form.getEmployeeId(), "APPROVED", form.getShiftDate()) > 0;
        if (onLeave)
            throw new BusinessException(
                    "Çalışan " +
                    form.getShiftDate().format(DateTimeFormatter.ofPattern("dd.MM.yyyy")) +
                    " tarihinde onaylı izinde. Vardiya ataması yapılamaz.");

        LocalDate saturday = (dow == DayOfWeek.SATURDAY)
                ? form.getShiftDate() : form.getShiftDate().minusDays(1);
        LocalDate sunday   = (dow == DayOfWeek.SUNDAY)
                ? form.getShiftDate() : form.getShiftDate().plusDays(1);

        if (shiftAssignmentRepository.countWeekendConflict(form.getEmployeeId(), saturday, sunday) > 0)
            throw new BusinessException(
                    "Bu çalışanın aynı hafta sonu için zaten bir vardiya ataması mevcut. " +
                    "Bir hafta sonuna en fazla 1 atama yapılabilir.");

        if (shiftAssignmentRepository.existsByEmployee_IdAndShiftDate(form.getEmployeeId(), form.getShiftDate()))
            throw new BusinessException("Bu çalışanın bu tarih için zaten bir vardiya ataması var.");

        Shift shift = shiftRepository.findById(form.getShiftId())
                .orElseThrow(() -> new EntityNotFoundException("Vardiya bulunamadı."));

        ShiftAssignment sa = ShiftAssignment.builder()
                .employee(emp)
                .shift(shift)
                .shiftDate(form.getShiftDate())
                .build();
        shiftAssignmentRepository.save(sa);

        auditLogRepository.save(AuditLog.builder()
                .actionType("INSERT").tableName("employee_shifts")
                .message("Vardiya atandı: Çalışan #" + form.getEmployeeId() +
                         " | Tarih: " + form.getShiftDate())
                .build());
        log.info("Vardiya atandı | empId={}, shiftId={}, tarih={}", form.getEmployeeId(), form.getShiftId(), form.getShiftDate());
    }

    private ShiftDto toDto(Shift s) {
        return ShiftDto.builder()
                .id(s.getId())
                .name(s.getName())
                .startTime(s.getStartTime())
                .endTime(s.getEndTime())
                .breakMinutes(s.getBreakMinutes() != null ? s.getBreakMinutes() : 60)
                .graceMinutes(s.getGraceMinutes() != null ? s.getGraceMinutes() : 15)
                .workType(s.getWorkType())
                .active(s.isActive())
                .build();
    }

    private ShiftAssignmentDto toAssignmentDto(ShiftAssignment sa) {
        return ShiftAssignmentDto.builder()
                .id(sa.getId())
                .employeeId(sa.getEmployee().getId())
                .employeeFullName(sa.getEmployee().getFirstName() + " " + sa.getEmployee().getLastName())
                .shiftId(sa.getShift().getId())
                .shiftName(sa.getShift().getName())
                .effectiveFrom(sa.getEffectiveFrom())
                .effectiveTo(sa.getEffectiveTo())
                .active(sa.isActive())
                .build();
    }
}
