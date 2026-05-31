package hrms.service;

import hrms.dao.*;
import hrms.domain.*;
import hrms.singleton.AppLogger;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;


public class EmployeeService {

    private final EmployeeDAO empDAO  = new EmployeeDAO();
    private final AppLogger   logger  = AppLogger.getInstance();

    public void addEmployee(Employee emp) throws SQLException {
        empDAO.save(emp);
        // trg_after_employee_insert tetiklenir -> 4 izin bakiyesi otomatik olusur
    }

    public void setManager(Employee emp, Employee manager) throws SQLException {
        emp.setManager(manager);
        empDAO.updateManager(emp);
    }

    public void updateSalary(Employee emp, BigDecimal newSalary) throws SQLException {
        emp.setBaseSalary(newSalary);
        empDAO.updateSalary(emp);
        // trg_salary_change tetiklenir -> audit_log otomatik yazilir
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

    public List<Employee> getAllForReportingSelection() throws SQLException {
        List<Employee> active = empDAO.findAllActive();
        List<Employee> inactive = empDAO.findAllInactive();
        List<Employee> all = new ArrayList<>(active.size() + inactive.size());
        all.addAll(active);
        all.addAll(inactive);
        return all;
    }

    public List<Employee> getByDepartment(Long deptId) throws SQLException {
        return empDAO.findByDepartment(deptId);
    }

    public List<Employee> getByDepartmentForReporting(Long deptId) throws SQLException {
        return empDAO.findByDepartmentForReporting(deptId);
    }

    public void updateRoleAndDepartment(Long empId, Long deptId, Long roleId) throws SQLException {
        empDAO.updateRoleAndDepartment(empId, deptId, roleId);
    }

    public void updateEmployee(Employee emp) throws SQLException {
        empDAO.updateEmployee(emp);
    }
}
