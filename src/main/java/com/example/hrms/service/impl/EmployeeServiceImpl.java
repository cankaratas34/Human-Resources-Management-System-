package com.example.hrms.service.impl;

import com.example.hrms.common.dto.PaginationMeta;
import com.example.hrms.common.dto.ServiceResponse;
import com.example.hrms.dto.EmployeeDto;
import com.example.hrms.entity.*;
import com.example.hrms.mapper.EmployeeMapper;
import com.example.hrms.repository.*;
import com.example.hrms.service.IEmployeeService;
import com.example.hrms.specification.EmployeeSpecification;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
public class EmployeeServiceImpl implements IEmployeeService {

    private final EmployeeRepository employeeRepository;
    private final DepartmentRepository departmentRepository;
    private final UserCredentialRepository userCredentialRepository;
    private final RoleRepository roleRepository;
    private final LeaveBalanceRepository leaveBalanceRepository;
    private final InternshipRepository internshipRepository;
    private final EmployeeMapper employeeMapper;
    private final PasswordEncoder passwordEncoder;
    private final LeaveRequestRepository leaveRequestRepository;
    private final ExpenseRepository expenseRepository;

    @Override
    @Transactional(readOnly = true)
    public ServiceResponse<EmployeeDto> findPage(Pageable pageable, String keyword) {
        return findPage(pageable, keyword, null);
    }

    @Override
    @Transactional(readOnly = true)
    public ServiceResponse<EmployeeDto> findPage(Pageable pageable, String keyword, String excludeSystemRole) {
        return findPage(pageable, keyword, excludeSystemRole, false);
    }

    @Override
    @Transactional(readOnly = true)
    public ServiceResponse<EmployeeDto> findPage(Pageable pageable, String keyword, String excludeSystemRole, boolean activeOnly) {
        log.info("Çalışan sayfalı liste | sayfa={}, boyut={}, anahtar={}, hariçRol={}, sadecaAktif={}",
                pageable.getPageNumber(), pageable.getPageSize(), keyword, excludeSystemRole, activeOnly);
        Specification<Employee> spec = EmployeeSpecification.keyword(keyword)
                .and(EmployeeSpecification.excludeSystemRole(excludeSystemRole))
                .and(EmployeeSpecification.activeOnly(activeOnly));
        Page<Employee> page = employeeRepository.findAll(spec, pageable);
        PaginationMeta pagination = PaginationMeta.builder()
                .page(page.getNumber()).size(page.getSize())
                .totalElements(page.getTotalElements()).totalPages(page.getTotalPages())
                .build();
        return ServiceResponse.successList(page.map(employeeMapper::toDto).getContent(), pagination);
    }

    @Override
    @Transactional(readOnly = true)
    public ServiceResponse<EmployeeDto> getById(Long id) {
        log.info("Çalışan detay sorgusu | id={}", id);
        return employeeRepository.findById(id)
                .map(e -> ServiceResponse.successEntity(employeeMapper.toDto(e)))
                .orElseGet(() -> ServiceResponse.failure("Çalışan bulunamadı."));
    }

    @Override
    @Transactional
    public ServiceResponse<EmployeeDto> create(EmployeeDto dto) {
        log.info("Çalışan oluşturma | e-posta={}", dto.getEmail());

        if (dto.getHireDate() != null && dto.getHireDate().isAfter(LocalDate.now())) {
            return ServiceResponse.failure("İşe giriş tarihi bugünden ileri bir tarih olamaz.");
        }

        if (!StringUtils.hasText(dto.getPassword())) {
            return ServiceResponse.failure("Yeni çalışan için şifre zorunludur.");
        }
        if (employeeRepository.existsByEmailIgnoreCase(dto.getEmail())) {
            return ServiceResponse.failure("Bu e-posta ile kayıtlı çalışan zaten var.");
        }

        Optional<Department> deptOpt = departmentRepository.findById(dto.getDepartmentId());
        if (deptOpt.isEmpty()) {
            return ServiceResponse.failure("Geçerli bir departman seçilmelidir.");
        }

        String userRole = StringUtils.hasText(dto.getSystemRole()) ? dto.getSystemRole() : "EMPLOYEE";

        if ("MANAGER".equals(userRole)) {
            long existing = employeeRepository.countActiveManagersByDepartment(dto.getDepartmentId(), -1L);
            if (existing >= 1)
                return ServiceResponse.failure(
                        "Bu departmanda zaten aktif bir yönetici mevcut. Her departmanda yalnızca 1 yönetici olabilir.");
        }

        if ("HR_ADMIN".equals(userRole) && dto.getManagerId() != null) {
            return ServiceResponse.failure("HR Direktörü rolündeki çalışana yönetici atanamaz.");
        }

        UserCredential userCred = UserCredential.builder()
                .username(dto.getEmail().toLowerCase().trim())
                .passwordHash(passwordEncoder.encode(dto.getPassword()))
                .role(userRole)
                .active(true)
                .build();
        userCred = userCredentialRepository.save(userCred);

        Role jobRole = (dto.getRoleId() != null)
                ? roleRepository.findById(dto.getRoleId()).orElse(null)
                : roleRepository.findByDepartmentId(deptOpt.get().getId()).stream().findFirst()
                        .orElseGet(() -> roleRepository.findByActiveTrue().stream().findFirst().orElse(null));

        Employee emp = employeeMapper.toNewEntity(dto, deptOpt.get());
        emp.setUser(userCred);
        emp.setRole(jobRole);
        applyManager(emp, dto.getManagerId());
        try {
            Employee saved = employeeRepository.save(emp);

            short year = (short) LocalDate.now().getYear();
            Map.of("ANNUAL_LEAVE", 14, "SICK_LEAVE", 10, "MARRIAGE_LEAVE", 5, "UNPAID_LEAVE", 5)
                    .forEach((type, days) -> leaveBalanceRepository.save(
                            LeaveBalance.builder()
                                    .employee(saved)
                                    .leaveType(type)
                                    .year(year)
                                    .totalEntitlement(BigDecimal.valueOf(days))
                                    .usedDays(BigDecimal.ZERO)
                                    .build()));

            if ("INTERN".equals(userRole)) {
                internshipRepository.save(Internship.builder()
                        .employee(saved)
                        .universityName("Belirtilmemiş")
                        .startDate(saved.getHireDate())
                        .endDate(saved.getHireDate().plusMonths(6))
                        .status("active")
                        .build());
            }

            log.info("Çalışan oluşturuldu | id={}, rol={}", saved.getId(), userRole);
            return ServiceResponse.successEntity(employeeMapper.toDto(saved));
        } catch (DataIntegrityViolationException e) {
            return handleIntegrityViolation(e);
        }
    }

    @Override
    @Transactional
    public ServiceResponse<EmployeeDto> update(Long id, EmployeeDto dto) {
        log.info("Çalışan güncelleme | id={}", id);
        Optional<Employee> existingOpt = employeeRepository.findById(id);
        if (existingOpt.isEmpty()) {
            return ServiceResponse.failure("Güncellenecek çalışan bulunamadı.");
        }
        if (employeeRepository.existsByEmailIgnoreCaseAndIdNot(dto.getEmail(), id)) {
            return ServiceResponse.failure("Bu e-posta başka bir çalışana ait.");
        }
        Optional<Department> deptOpt = departmentRepository.findById(dto.getDepartmentId());
        if (deptOpt.isEmpty()) {
            return ServiceResponse.failure("Geçerli bir departman seçilmelidir.");
        }

        if (dto.getHireDate() != null && dto.getHireDate().isAfter(LocalDate.now())) {
            return ServiceResponse.failure("İşe giriş tarihi bugünden ileri bir tarih olamaz.");
        }

        String newRole = StringUtils.hasText(dto.getSystemRole()) ? dto.getSystemRole() : null;

        if ("MANAGER".equals(newRole)) {
            long count = employeeRepository.countActiveManagersByDepartment(dto.getDepartmentId(), id);
            if (count >= 1)
                return ServiceResponse.failure(
                        "Bu departmanda zaten aktif bir yönetici mevcut. Her departmanda yalnızca 1 yönetici olabilir.");
        }

        if ("HR_ADMIN".equals(newRole) && dto.getManagerId() != null) {
            return ServiceResponse.failure("HR Direktörü rolündeki çalışana yönetici atanamaz.");
        }

        Employee existing = existingOpt.get();
        employeeMapper.copyToEntity(dto, existing, deptOpt.get());
        applyManager(existing, dto.getManagerId());
        if (dto.getRoleId() != null) {
            roleRepository.findById(dto.getRoleId()).ifPresent(existing::setRole);
        }

        if (existing.getUser() != null) {
            if (StringUtils.hasText(dto.getSystemRole())) {
                existing.getUser().setRole(dto.getSystemRole());
            }
            if (StringUtils.hasText(dto.getPassword())) {
                existing.getUser().setPasswordHash(passwordEncoder.encode(dto.getPassword()));
            }
            userCredentialRepository.save(existing.getUser());
        }

        try {
            Employee saved = employeeRepository.save(existing);
            return ServiceResponse.successEntity(employeeMapper.toDto(saved));
        } catch (DataIntegrityViolationException e) {
            return handleIntegrityViolation(e);
        }
    }

    @Override
    @Transactional
    public ServiceResponse<EmployeeDto> toggleActive(Long id) {
        log.info("Çalışan aktiflik değiştirme | id={}", id);
        Employee emp = employeeRepository.findById(id).orElse(null);
        if (emp == null) return ServiceResponse.failure("Çalışan bulunamadı.");

        boolean nowActive = !emp.isActive();

        if (!nowActive) {
            long pendingLeaves = leaveRequestRepository.findByEmployeeIdAndStatus(id, "PENDING").size();
            if (pendingLeaves > 0)
                return ServiceResponse.failure(
                        "Çalışanın " + pendingLeaves + " bekleyen izin talebi var. Önce bunları sonuçlandırın.");

            long pendingExpenses = expenseRepository.findByEmployeeIdAndStatus(id, "PENDING").size();
            if (pendingExpenses > 0)
                return ServiceResponse.failure(
                        "Çalışanın " + pendingExpenses + " bekleyen harcama talebi var. Önce bunları sonuçlandırın.");

            if ("MANAGER".equals(emp.getSystemRole())) {
                Employee hrManager = employeeRepository.findFirstByUser_RoleAndActiveTrue("HR_MANAGER").orElse(null);
                List<Employee> team = employeeRepository.findByManager_Id(id);
                for (Employee member : team) {
                    member.setManager(hrManager);
                    employeeRepository.save(member);
                }
                log.info("Yönetici pasifleştirildi; {} ekip üyesi HR_MANAGER'a aktarıldı | managerId={}", team.size(), id);
            }

            if (emp.getUser() != null) {
                emp.getUser().setActive(false);
                userCredentialRepository.save(emp.getUser());
            }
        } else {
            if (emp.getUser() != null) {
                emp.getUser().setActive(true);
                userCredentialRepository.save(emp.getUser());
            }
        }

        emp.setActive(nowActive);
        employeeRepository.save(emp);
        String msg = nowActive ? "Çalışan aktifleştirildi." : "Çalışan pasifleştirildi.";
        log.info("{} | id={}", msg, id);
        return ServiceResponse.successMessage(msg);
    }

    private void applyManager(Employee emp, Long managerId) {
        if (managerId != null) {
            employeeRepository.findById(managerId).ifPresent(emp::setManager);
        } else {
            emp.setManager(null);
        }
    }

    private ServiceResponse<EmployeeDto> handleIntegrityViolation(DataIntegrityViolationException e) {
        String msg = e.getMessage() != null ? e.getMessage().toLowerCase() : "";
        if (msg.contains("phone")) {
            return ServiceResponse.failure("Bu telefon numarası zaten kayıtlı.");
        }
        if (msg.contains("email")) {
            return ServiceResponse.failure("Bu e-posta adresi zaten kayıtlı.");
        }
        return ServiceResponse.failure("Kayıt kaydedilemedi: veri bütünlüğü hatası.");
    }
}
