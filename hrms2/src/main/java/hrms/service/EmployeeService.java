package hrms.service;

import hrms.dao.*;
import hrms.domain.*;
import hrms.singleton.AppLogger;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.List;

/**
 * EmployeeService.java
 * package: hrms.service
 * Week 6: Service Layer — sits between UI and DAO
 */
public class EmployeeService {

    private final EmployeeDAO empDAO  = new EmployeeDAO();
    private final AppLogger   logger  = AppLogger.getInstance();

    public void addEmployee(Employee emp) throws SQLException {
        empDAO.save(emp);
        // trg_after_employee_insert fires -> 4 leave balances created automatically
    }

    public void setManager(Employee emp, Employee manager) throws SQLException {
        emp.setManager(manager);
        empDAO.updateManager(emp);
    }

    public void updateSalary(Employee emp, BigDecimal newSalary) throws SQLException {
        emp.setBaseSalary(newSalary);
        empDAO.updateSalary(emp);
        // trg_salary_change fires -> audit_log written automatically
    }

    public void deactivate(Long empId, Long actorId) throws SQLException {
        empDAO.softDelete(empId, actorId);
    }

    public void activate(Long empId) throws SQLException {
        empDAO.activate(empId);
    }

    public Employee findById(Long id) throws SQLException {
        return empDAO.findById(id);
    }

    public Employee findByUsername(String username) throws SQLException {
        return empDAO.findByUsername(username);
    }

    public List<Employee> getAllActive() throws SQLException {
        return empDAO.findAllActive();
    }

    public List<Employee> getAllInactive() throws SQLException {
        return empDAO.findAllInactive();
    }

    public List<Employee> getByDepartment(Long deptId) throws SQLException {
        return empDAO.findByDepartment(deptId);
    }

    public void updateRoleAndDepartment(Long empId, Long deptId, Long roleId) throws SQLException {
        empDAO.updateRoleAndDepartment(empId, deptId, roleId);
    }

    public void updateEmployee(Employee emp) throws SQLException {
        empDAO.updateEmployee(emp);
    }
}
