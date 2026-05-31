package hrms.domain;

import java.time.LocalDate;


public class ShiftAssignment {

    private Long      id;
    private Employee  employee;
    private Shift     shift;
    private LocalDate effectiveFrom;
    private LocalDate effectiveTo;
    private boolean   isActive;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Employee getEmployee() { return employee; }
    public void setEmployee(Employee employee) { this.employee = employee; }
    public Shift getShift() { return shift; }
    public void setShift(Shift shift) { this.shift = shift; }
    public LocalDate getEffectiveFrom() { return effectiveFrom; }
    public void setEffectiveFrom(LocalDate effectiveFrom) { this.effectiveFrom = effectiveFrom; }
    public LocalDate getEffectiveTo() { return effectiveTo; }
    public void setEffectiveTo(LocalDate effectiveTo) { this.effectiveTo = effectiveTo; }
    public boolean isActive() { return isActive; }
    public void setActive(boolean active) { isActive = active; }

    public boolean isEffectiveOn(LocalDate date) {
        if (date == null || effectiveFrom == null) return false;
        boolean starts = !date.isBefore(effectiveFrom);
        boolean ends = effectiveTo == null || !date.isAfter(effectiveTo);
        return starts && ends;
    }

    @Override
    public String toString() {
        return employee.getFullName() + " -> " + shift.getName() + " (" + effectiveFrom + ")";
    }
}

