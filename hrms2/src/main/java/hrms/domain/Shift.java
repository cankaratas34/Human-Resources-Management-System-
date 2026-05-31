package hrms.domain;

import java.time.LocalTime;


public class Shift {

    private Long      id;
    private String    name;
    private LocalTime startTime;
    private LocalTime endTime;
    private int       breakMinutes;
    private int       graceMinutes;
    private String    workType;   // Calisma tipi: OFFICE | REMOTE | HYBRID | FIELD
    private boolean   isActive;

    public Shift() {}

    public Shift(String name, LocalTime startTime, LocalTime endTime, String workType) {
        this.name = name;
        this.startTime = startTime;
        this.endTime = endTime;
        this.workType = workType;
        this.breakMinutes = 60;
        this.graceMinutes = 15;
        this.isActive = true;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public LocalTime getStartTime() { return startTime; }
    public void setStartTime(LocalTime startTime) { this.startTime = startTime; }
    public LocalTime getEndTime() { return endTime; }
    public void setEndTime(LocalTime endTime) { this.endTime = endTime; }
    public int getBreakMinutes() { return breakMinutes; }
    public void setBreakMinutes(int breakMinutes) { this.breakMinutes = breakMinutes; }
    public int getGraceMinutes() { return graceMinutes; }
    public void setGraceMinutes(int graceMinutes) { this.graceMinutes = graceMinutes; }
    public String getWorkType() { return workType; }
    public void setWorkType(String workType) { this.workType = workType; }
    public boolean isActive() { return isActive; }
    public void setActive(boolean active) { isActive = active; }

    @Override
    public String toString() {
        return name + " [" + startTime + " - " + endTime + "]";
    }
}

