package com.example.hrms.service;

import com.example.hrms.dto.CreateProjectForm;
import com.example.hrms.entity.*;
import com.example.hrms.exception.BusinessException;
import com.example.hrms.repository.*;
import com.example.hrms.service.impl.ProjectServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ProjectServiceImplTest {

    @Mock ProjectRepository        projectRepository;
    @Mock ProjectMemberRepository  projectMemberRepository;
    @Mock EmployeeRepository       employeeRepository;
    @Mock DepartmentRepository     departmentRepository;
    @Mock AuditLogRepository       auditLogRepository;
    @Mock ManagerNotificationRepository notificationRepository;

    @InjectMocks ProjectServiceImpl projectService;

    private Department  department;
    private Employee    manager;
    private CreateProjectForm validForm;

    @BeforeEach
    void setUp() {
        department = Department.builder().name("Yazılım").build();
        department.setId(10L);

        UserCredential managerCred = UserCredential.builder()
                .username("mgr@company.com").passwordHash("hash").role("MANAGER").build();
        manager = Employee.builder()
                .firstName("Mert").lastName("Yönetici")
                .email("mgr@company.com").phone("5550001111")
                .identityNumber("11111111111")
                .hireDate(LocalDate.now().minusYears(3))
                .active(true).user(managerCred).department(department).build();
        manager.setId(5L);

        validForm = new CreateProjectForm();
        validForm.setName("Yeni CRM Sistemi");
        validForm.setDepartmentId(10L);
        validForm.setStartDate(LocalDate.now().plusDays(1));
        validForm.setEndDate(LocalDate.now().plusMonths(6));
        validForm.setDescription("Müşteri yönetim projesi");
        validForm.setStatus("active");
    }

@Test
    @DisplayName("Geçmiş başlangıç tarihi ile proje oluşturulunca BusinessException fırlatılmalı")
    void shouldThrowExceptionWhenProjectStartDateIsInPast() {
        validForm.setStartDate(LocalDate.now().minusDays(1));

        BusinessException ex = assertThrows(BusinessException.class,
                () -> projectService.createFromForm(validForm, 1L, "HR_ADMIN"));

        assertEquals("Başlangıç tarihi geçmiş bir tarih olamaz.", ex.getMessage());
    }

    @Test
    @DisplayName("Geçmiş bitiş tarihi ile proje oluşturulunca BusinessException fırlatılmalı")
    void shouldThrowExceptionWhenProjectEndDateIsInPast() {
        validForm.setStartDate(LocalDate.now().plusDays(1));
        validForm.setEndDate(LocalDate.now().minusDays(1));

        BusinessException ex = assertThrows(BusinessException.class,
                () -> projectService.createFromForm(validForm, 1L, "HR_ADMIN"));

        assertEquals("Bitiş tarihi geçmiş bir tarih olamaz.", ex.getMessage());
    }

    @Test
    @DisplayName("Bitiş tarihi başlangıçtan önce olursa BusinessException fırlatılmalı")
    void shouldThrowExceptionWhenProjectEndDateIsBeforeStartDate() {
        validForm.setStartDate(LocalDate.now().plusMonths(3));
        validForm.setEndDate(LocalDate.now().plusDays(1));

        BusinessException ex = assertThrows(BusinessException.class,
                () -> projectService.createFromForm(validForm, 1L, "HR_ADMIN"));

        assertEquals("Bitiş tarihi başlangıç tarihinden önce olamaz.", ex.getMessage());
    }

    @Test
    @DisplayName("Var olan proje adıyla yeni proje oluşturulunca BusinessException fırlatılmalı")
    void shouldThrowExceptionWhenProjectNameAlreadyExists() {
        when(projectRepository.existsByName("Yeni CRM Sistemi")).thenReturn(true);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> projectService.createFromForm(validForm, 1L, "HR_ADMIN"));

        assertTrue(ex.getMessage().contains("Yeni CRM Sistemi"));
        assertTrue(ex.getMessage().contains("zaten mevcut"));
    }

    @Test
    @DisplayName("MANAGER başka departman için proje oluşturmaya çalışırsa BusinessException fırlatılmalı")
    void shouldThrowExceptionWhenManagerCreatesProjectForAnotherDepartment() {
        validForm.setDepartmentId(99L);
        when(employeeRepository.findById(5L)).thenReturn(Optional.of(manager));

        BusinessException ex = assertThrows(BusinessException.class,
                () -> projectService.createFromForm(validForm, 5L, "MANAGER"));

        assertTrue(ex.getMessage().contains("kendi departmanınız"));
    }

    @Test
    @DisplayName("Geçerli form ile proje başarıyla oluşturulmalı ve veritabanına kaydedilmeli")
    void shouldCreateProjectSuccessfullyWhenFormIsValid() {
        when(projectRepository.existsByName("Yeni CRM Sistemi")).thenReturn(false);
        when(departmentRepository.findById(10L)).thenReturn(Optional.of(department));

        Project savedProject = Project.builder()
                .name("Yeni CRM Sistemi").department(department)
                .startDate(validForm.getStartDate()).endDate(validForm.getEndDate())
                .status("active").active(true).build();
        savedProject.setId(100L);

        when(projectRepository.save(any(Project.class))).thenReturn(savedProject);
        when(employeeRepository.findActiveManagerByDepartment(10L)).thenReturn(Optional.empty());
        when(auditLogRepository.save(any(AuditLog.class))).thenReturn(null);

        assertDoesNotThrow(() -> projectService.createFromForm(validForm, 1L, "HR_ADMIN"));
        verify(projectRepository).save(argThat(p -> "Yeni CRM Sistemi".equals(p.getName())));
    }

@Test
    @DisplayName("İptal edilmiş projenin durumu değiştirilemez — BusinessException fırlatılmalı")
    void shouldThrowExceptionWhenChangingStatusOfCancelledProject() {
        Project cancelled = Project.builder()
                .name("Eski Proje").status("cancelled")
                .startDate(LocalDate.now().minusMonths(6))
                .endDate(LocalDate.now().minusMonths(1))
                .build();
        cancelled.setId(1L);
        when(projectRepository.findById(1L)).thenReturn(Optional.of(cancelled));

        BusinessException ex = assertThrows(BusinessException.class,
                () -> projectService.changeProjectStatus(1L, "active", null));

        assertEquals("İptal edilmiş bir projenin durumu değiştirilemez.", ex.getMessage());
    }

    @Test
    @DisplayName("Aktif proje 'Beklemede' durumuna alınamaz — BusinessException fırlatılmalı")
    void shouldThrowExceptionWhenMovingActiveProjectToPending() {
        Project active = Project.builder()
                .name("Canlı Proje").status("active")
                .startDate(LocalDate.now().minusDays(10))
                .endDate(LocalDate.now().plusMonths(3))
                .build();
        active.setId(2L);
        when(projectRepository.findById(2L)).thenReturn(Optional.of(active));

        BusinessException ex = assertThrows(BusinessException.class,
                () -> projectService.changeProjectStatus(2L, "pending", null));

        assertTrue(ex.getMessage().contains("Aktif"));
    }

@Test
    @DisplayName("HR Admin kendisini projeye ekleyemez — BusinessException fırlatılmalı")
    void shouldThrowExceptionWhenHrAdminTriesToAddHimselfToProject() {
        BusinessException ex = assertThrows(BusinessException.class,
                () -> projectService.addMemberWithAuth(1L, 42L, "HR_ADMIN", 42L));

        assertEquals("HR Admin kendisini bir projeye ekleyemez.", ex.getMessage());
    }

    @Test
    @DisplayName("Tamamlanmış projeye üye eklenemez — BusinessException fırlatılmalı")
    void shouldThrowExceptionWhenAddingMemberToCompletedProject() {
        Project completed = Project.builder()
                .name("Bitti Proje").status("completed")
                .startDate(LocalDate.now().minusMonths(6))
                .endDate(LocalDate.now().minusMonths(1))
                .build();
        completed.setId(5L);
        when(projectRepository.findById(5L)).thenReturn(Optional.of(completed));

        BusinessException ex = assertThrows(BusinessException.class,
                () -> projectService.addMemberWithAuth(5L, 10L, "HR_ADMIN", 99L));

        assertTrue(ex.getMessage().contains("Tamamlanmış") || ex.getMessage().contains("iptal"));
    }

    @Test
    @DisplayName("5 aktif projesi olan çalışan projeye eklenemez — BusinessException fırlatılmalı")
    void shouldThrowExceptionWhenEmployeeAlreadyHas5ActiveProjects() {
        Project active = Project.builder()
                .name("Dev Proje").status("active")
                .startDate(LocalDate.now().minusDays(5))
                .endDate(LocalDate.now().plusMonths(2))
                .build();
        active.setId(3L);
        when(projectRepository.findById(3L)).thenReturn(Optional.of(active));
        when(projectMemberRepository.countActiveProjectsForEmployee(20L)).thenReturn(5L);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> projectService.addMemberWithAuth(3L, 20L, "HR_ADMIN", 99L));

        assertTrue(ex.getMessage().contains("5 aktif proje") || ex.getMessage().contains("maksimum"));
    }

@Test
    @DisplayName("Son tarih geriye alınamaz — mevcut tarihten önce tarih girilirse BusinessException fırlatılmalı")
    void shouldThrowExceptionWhenExtendingDeadlineToEarlierDate() {
        Project active = Project.builder()
                .name("Uzat Projesi").status("active")
                .startDate(LocalDate.now().minusDays(10))
                .endDate(LocalDate.now().plusMonths(3))
                .build();
        active.setId(7L);
        when(projectRepository.findById(7L)).thenReturn(Optional.of(active));

        LocalDate earlierDate = LocalDate.now().plusDays(1);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> projectService.extendProjectDeadline(7L, earlierDate));

        assertTrue(ex.getMessage().contains("ileri olmalıdır"));
    }

    @Test
    @DisplayName("Beklemede durumundaki proje için son tarih uzatılamaz — BusinessException fırlatılmalı")
    void shouldThrowExceptionWhenExtendingDeadlineForPendingProject() {
        Project pending = Project.builder()
                .name("Bekleyen Proje").status("pending")
                .startDate(LocalDate.now().plusDays(5))
                .endDate(LocalDate.now().plusMonths(2))
                .build();
        pending.setId(8L);
        when(projectRepository.findById(8L)).thenReturn(Optional.of(pending));

        BusinessException ex = assertThrows(BusinessException.class,
                () -> projectService.extendProjectDeadline(8L, LocalDate.now().plusMonths(6)));

        assertTrue(ex.getMessage().contains("aktif") || ex.getMessage().contains("tamamlanmış"));
    }
}
