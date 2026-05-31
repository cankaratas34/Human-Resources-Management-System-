package hrms.ui;

import hrms.domain.Department;
import hrms.domain.Employee;
import hrms.domain.Role;

public final class UpdateVerify {

    private UpdateVerify() {}

    public static boolean eqTrim(String a, String b) {
        if (a == null && b == null) return true;
        if (a == null || b == null) return false;
        return a.trim().equals(b.trim());
    }

    public static long managerId(Department d) {
        if (d == null || d.getManager() == null || d.getManager().getId() == null) return -1L;
        return d.getManager().getId();
    }

    public static boolean sameDeptId(Department a, Department b) {
        if (a == null || b == null) return a == b;
        if (a.getId() == null || b.getId() == null) return false;
        return a.getId().equals(b.getId());
    }

    public static boolean sameRoleId(Role a, Role b) {
        if (a == null || b == null) return a == b;
        if (a.getId() == null || b.getId() == null) return false;
        return a.getId().equals(b.getId());
    }

    public static boolean verifyDepartment(Department persisted, Department expected) {
        if (persisted == null || expected == null) return false;

        // Eski sema notu:
        // DB'de work_type kolonu yoksa DAO HYBRID'e duser; update tarafindaki yedek akista
        // secilen deger kalici yazilamayabilir. Yanlis uyariyi onlemek icin HYBRID uyumlu kabul edilir.
        boolean workTypeCompatible = persisted.getWorkType() == expected.getWorkType()
                || persisted.getWorkType() == Department.WorkType.HYBRID;

        return eqTrim(persisted.getName(), expected.getName())
                && eqTrim(persisted.getLocation(), expected.getLocation())
                && eqTrim(persisted.getBudgetCode(), expected.getBudgetCode())
                && workTypeCompatible
                && managerId(persisted) == managerId(expected);
    }

    public static boolean verifyEmployee(Employee persisted, Employee expected) {
        return persisted != null
                && eqTrim(persisted.getFirstName(), expected.getFirstName())
                && eqTrim(persisted.getLastName(), expected.getLastName())
                && eqTrim(persisted.getPhone(), expected.getPhone())
                && eqTrim(persisted.getGender(), expected.getGender())
                && persisted.getBirthDate().equals(expected.getBirthDate())
                && persisted.getHireDate().equals(expected.getHireDate())
                && persisted.getBaseSalary().compareTo(expected.getBaseSalary()) == 0
                && eqTrim(persisted.getEmploymentStatus(), expected.getEmploymentStatus())
                && sameDeptId(persisted.getDepartment(), expected.getDepartment())
                && sameRoleId(persisted.getRole(), expected.getRole())
                && eqTrim(persisted.getUsername(), expected.getUsername())
                && eqTrim(persisted.getPasswordHash(), expected.getPasswordHash())
                && eqTrim(persisted.getSystemRole(), expected.getSystemRole());
    }
}
