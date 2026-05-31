package hrms.domain;

import org.junit.jupiter.api.Test;
import java.time.LocalDate;
import static org.junit.jupiter.api.Assertions.*;

public class LeaveManagementTest {

    @Test
    public void testLeaveRequest_TotalDaysCalculation() {
        Department dept = new Department("IT", "Bursa", "C");
        Role role = new Role("Dev", dept, java.math.BigDecimal.ZERO, java.math.BigDecimal.TEN, "Desc");
        Employee reqEmp = new Employee.Builder("88", "w@w.com").firstName("Ali").lastName("Ali").department(dept).role(role).build();

        LocalDate start = LocalDate.of(2026, 5, 1);
        LocalDate end = LocalDate.of(2026, 5, 5);
        LeaveRequest req = new LeaveRequest(reqEmp, "ANNUAL_LEAVE", start, end, "Dinlenme");

        // 1 ile 5 Mayıs arası iznin 5 tam gün olduğunu doğrulayalım (TotalDays Formül Testi)
        assertEquals(5, req.getTotalDays(), "1 Mayıs - 5 Mayıs arası 5 tam gündür.");
        assertEquals("PENDING", req.getStatus(), "Varsayılan talep durumu PENDING olmalıdır.");
    }

    @Test
    public void testLeaveBalance_UpdateAndRead() {
        LeaveBalance balance = new LeaveBalance();
        balance.setTotalDays(20);
        balance.setUsedDays(5);
        // availableDays Normalde trigger ile hesaplanır ama setter test edelim
        balance.setAvailableDays(15);
        balance.setLeaveType("ANNUAL");

        assertEquals(20, balance.getTotalDays());
        assertEquals(15, balance.getAvailableDays());
        assertTrue(balance.toString().contains("15/20 days left"));
    }

    @Test
    public void testLeaveApprovalWorkflow_DataBinding() {
        LeaveApprovalWorkflow workflowLayer = new LeaveApprovalWorkflow();
        workflowLayer.setId(10L);
        workflowLayer.setApprovalLevel(1);
        workflowLayer.setAction("APPROVED");
        workflowLayer.setReason("Uygundur");

        assertEquals(1, workflowLayer.getApprovalLevel());
        assertEquals("APPROVED", workflowLayer.getAction());
        assertEquals("Uygundur", workflowLayer.getReason());
    }

    @Test
    public void testManagerNotification_StatusCheck() {
        ManagerNotification notification = new ManagerNotification();
        notification.setNotificationType("FORWARDED");
        notification.setRead(false); // Okunmadı olarak ayarla

        assertEquals("FORWARDED", notification.getNotificationType());
        assertFalse(notification.isRead());

        // Okunduya çevirme işlemi
        notification.setRead(true);
        assertTrue(notification.isRead());
    }
}
