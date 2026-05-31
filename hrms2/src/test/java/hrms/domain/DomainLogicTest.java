package hrms.domain;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import java.time.LocalDate;
import static org.junit.jupiter.api.Assertions.*;

public class DomainLogicTest {

    private Department testDept;
    private Role testRole;

    @BeforeEach
    public void setUp() {
        // Her testten önce dummy bağımlılıklar oluşturulur.
        testDept = new Department("IT", "Istanbul", "IT-01");
        testRole = new Role("Developer", testDept, new BigDecimal("5000"), new BigDecimal("10000"), "Software Dev");
    }

    // 1. Employee - Builder Pattern Validation Testleri
    @Test
    public void testEmployeeBuilder_ThrowsExceptionIfFirstNameIsBlank() {
        Employee.Builder builder = new Employee.Builder("12345678910", "test@hrms.com")
                .firstName("") // BOŞ DEĞER (HATA BEKLENİYOR)
                .lastName("Doe")
                .department(testDept)
                .role(testRole);

        Exception exception = assertThrows(IllegalStateException.class, builder::build);
        assertTrue(exception.getMessage().contains("firstName required"));
    }

    @Test
    public void testEmployeeBuilder_CreatesDefaultUsernameIfBlank() {
        Employee emp = new Employee.Builder("12345678910", "test@hrms.com")
                .firstName("John")
                .lastName("Doe")
                .username("") // Kullanıcı adı girilmedi
                .department(testDept)
                .role(testRole)
                .build();

        // İş kuralı: username boş ise "default_user" atanır.
        assertEquals("default_user", emp.getUsername());
    }

    // 2. Project - Tarih Doğrulama (Date Validation) Testi
    @Test
    public void testProjectConstructor_ThrowsExceptionIfDeadlineBeforeStartDate() {
        LocalDate startDate = LocalDate.of(2026, 1, 10);
        LocalDate deadline = LocalDate.of(2026, 1, 5); // Bitiş < Başlangıç (Hata Bekleniyor)

        Exception exception = assertThrows(IllegalArgumentException.class, () -> {
            new Project("Web App", testDept, startDate, deadline);
        });
        assertTrue(exception.getMessage().contains("Deadline cannot be before startDate"));
    }

    // 3. Allowance (Masraf/Ödenek) - Tutar Doğrulama Testi
    @Test
    public void testAllowanceConstructor_ThrowsExceptionIfAmountIsZeroOrNegative() {
        Employee emp = new Employee.Builder("123", "a@a.com")
                .firstName("Ali").lastName("Yilmaz").department(testDept).role(testRole).build();

        Exception exception = assertThrows(IllegalArgumentException.class, () -> {
            new Allowance(emp, "Food", BigDecimal.ZERO, LocalDate.now());
        });
        assertTrue(exception.getMessage().contains("Amount must be > 0"));
    }

    // 4. Internship - Sadece 'INTERN' Statülü Çalışanlara Atanabilme Testi
    @Test
    public void testInternshipBuilder_ThrowsExceptionIfEmployeeIsNotIntern() {
        Employee fullTimeEmp = new Employee.Builder("111", "ft@hrms.com")
                .firstName("Ayşe")
                .lastName("Kaya")
                .employmentStatus("FULL_TIME") // INTERN DEĞİL
                .department(testDept)
                .role(testRole)
                .build();

        Exception exception = assertThrows(IllegalArgumentException.class, () -> {
            new Internship.Builder(fullTimeEmp, "ITU");
        });
        assertTrue(exception.getMessage().contains("Only INTERN employees"));
    }

    // 5. ShiftAssignment - Tarih Aralıklarının Etkinlik (Effectiveness) Kontrolü
    @Test
    public void testShiftAssignment_IsEffectiveOn_ReturnsCorrectBoolean() {
        ShiftAssignment assignment = new ShiftAssignment();
        // 1 Nisan'dan 10 Nisan'a kadar geçerli olan vardiya ataması
        assignment.setEffectiveFrom(LocalDate.of(2026, 4, 1));
        assignment.setEffectiveTo(LocalDate.of(2026, 4, 10));

        // Test edilen tarihler
        LocalDate targetInside = LocalDate.of(2026, 4, 5);
        LocalDate targetBefore = LocalDate.of(2026, 3, 31);
        LocalDate targetAfter = LocalDate.of(2026, 4, 11);

        assertTrue(assignment.isEffectiveOn(targetInside), "5 Nisan aralığın içindedir, true dönmeli.");
        assertFalse(assignment.isEffectiveOn(targetBefore), "31 Mart aralıktan öncedir, false dönmeli.");
        assertFalse(assignment.isEffectiveOn(targetAfter), "11 Nisan aralıktan sonradır, false dönmeli.");
    }
}
