package hrms.domain;

import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import java.time.LocalDate;
import static org.junit.jupiter.api.Assertions.*;

public class CoreDomainTest {

    @Test
    public void testDepartment_CreationAndGetters() {
        Department dept = new Department("IT", "Istanbul", "IT01", Department.WorkType.HYBRID);
        assertEquals("IT", dept.getName());
        assertEquals("Istanbul", dept.getLocation());
        assertTrue(dept.isActive());
        assertEquals(Department.WorkType.HYBRID, dept.getWorkType());
    }

    @Test
    public void testRole_CreationAndSalaryValidation() {
        Department dept = new Department("HR", "Ankara", "HR01");
        Role role = new Role("Recruiter", dept, new BigDecimal("1000"), new BigDecimal("3000"), "HR Roles");

        assertEquals("Recruiter", role.getTitle());
        assertTrue(role.isActive());

        // Min > Max hata fırlatma testi
        Exception exception = assertThrows(IllegalArgumentException.class, () -> {
            new Role("Error Role", dept, new BigDecimal("5000"), new BigDecimal("1000"), "Error");
        });
        assertTrue(exception.getMessage().contains("max salary must be >= min salary"));
    }

    @Test
    public void testEmployee_InheritanceAndGetInfo() {
        Department dept = new Department("Finance", "Izmir", "FIN01");
        Role role = new Role("Accountant", dept, new BigDecimal("4000"), new BigDecimal("8000"), "Notes");

        Employee emp = new Employee.Builder("11223344", "finance@hrms.com")
                .firstName("Ali")
                .lastName("Veli")
                .department(dept)
                .role(role)
                .systemRole("EMPLOYEE")
                .build();

        // Person sınıfının getter'larının çalışıp çalışmadığı testi (Kalıtım kontrolü)
        assertEquals("11223344", emp.getNationalId());
        assertEquals("Ali Veli", emp.getFullName());
        
        // Polymorphic Output Kontrolü (Employee getInfo format test)
        assertTrue(emp.getInfo().contains("[EMPLOYEE]"));
        assertTrue(emp.getInfo().contains("Ali Veli"));
    }

    @Test
    public void testManager_ApproveAndRejectLeave() {
        // Manager'a has LeaveRequest onaylama metotlarını test eder
        Manager.Builder builder = new Manager.Builder("999888", "mgr@hrms.com");
        builder.firstName("Manager").lastName("Okan").department(new Department("IT", "B", "A")).role(new Role("R", null, BigDecimal.ZERO, BigDecimal.TEN, "Desc"));
        Manager manager = new Manager(builder);

        // Sahte(Fake) İzin Talebi
        Employee emp = new Employee.Builder("11", "q@q.com").firstName("q").lastName("q").department(new Department("D", "L", "B")).role(new Role("R", null, BigDecimal.ZERO, BigDecimal.TEN, "Desc")).build();
        LeaveRequest req = new LeaveRequest(emp, "ANNUAL", LocalDate.now(), LocalDate.now().plusDays(2), "Tatil");

        // Onay Testi
        manager.approveLeave(req);
        assertEquals("APPROVED", req.getStatus());
        assertEquals(manager, req.getApprovedBy());

        // Red Testi
        manager.rejectLeave(req);
        assertEquals("REJECTED", req.getStatus());
        assertEquals(manager, req.getApprovedBy());
    }
}
