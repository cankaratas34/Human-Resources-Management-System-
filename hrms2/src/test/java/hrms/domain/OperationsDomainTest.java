package hrms.domain;

import org.junit.jupiter.api.Test;
import java.time.LocalDate;
import static org.junit.jupiter.api.Assertions.*;

public class OperationsDomainTest {

    @Test
    public void testExpense_DefaultStatusIsPending() {
        Department dept = new Department("IT", "Test", "IT");
        Role role = new Role("Dev", dept, java.math.BigDecimal.ZERO, java.math.BigDecimal.TEN, "");
        Employee emp = new Employee.Builder("00", "p@p.com").firstName("P").lastName("P").department(dept).role(role).build();

        Expense expense = new Expense(emp, "Yemek", 150.50, LocalDate.now(), "MEAL");

        // Masraf ilk girildiğinde statüsü PENDING olmalıdır
        assertEquals("PENDING", expense.getStatus());
        assertEquals("MEAL", expense.getCategory());
        assertEquals(150.50, expense.getAmount());
        assertNotNull(expense.getCreatedAt());
    }

    @Test
    public void testShift_DataCheck() {
        Shift shift = new Shift();
        shift.setId(1L);
        shift.setName("Gece Vardiyası");
        shift.setStartTime(java.time.LocalTime.of(22, 0));
        shift.setEndTime(java.time.LocalTime.of(6, 0));

        assertEquals("Gece Vardiyası", shift.getName());
        assertEquals("22:00", shift.getStartTime().toString());
        assertEquals("06:00", shift.getEndTime().toString());
    }

    @Test
    public void testAttendance_CheckInAndCheckOut() {
        java.time.LocalTime checkInTime = java.time.LocalTime.of(8, 30);
        java.time.LocalTime checkOutTime = java.time.LocalTime.of(17, 30);

        Attendance attendance = new Attendance();
        attendance.setCheckIn(checkInTime);
        attendance.setCheckOut(checkOutTime);
        attendance.setStatus("PRESENT");

        assertEquals("PRESENT", attendance.getStatus());
        assertEquals(checkInTime, attendance.getCheckIn());
        // Aynı gün çıkış yapıldığını doğrula
        assertTrue(attendance.getCheckOut().isAfter(attendance.getCheckIn()));
    }

    @Test
    public void testPerformanceReview_Limits() {
        Department dept = new Department("IT", "Test", "IT");
        Role role = new Role("Dev", dept, java.math.BigDecimal.ZERO, java.math.BigDecimal.TEN, "");
        Employee emp = new Employee.Builder("00", "p@p.com").firstName("P").lastName("P").department(dept).role(role).build();

        PerformanceReview review = new PerformanceReview.Builder(emp, emp, "2026-Q1")
                .technicalScore(5)   // Maksimum puan (1-5 aralığı)
                .softSkillsScore(5)
                .feedback("Gelişime açık, çok başarılı.")
                .build();

        assertEquals(5, review.getTechnicalScore());
        assertEquals(5, review.getSoftSkillsScore());
        assertEquals("Gelişime açık, çok başarılı.", review.getFeedback());
    }
}
