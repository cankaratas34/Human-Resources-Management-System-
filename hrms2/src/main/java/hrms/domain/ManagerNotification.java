package hrms.domain;

import java.time.LocalDateTime;

public class ManagerNotification {

    private Long          id;
    private Employee      manager;
    private LeaveRequest  leaveRequest;
    private String        notificationType;  // NEW_REQUEST, APPROVED, REJECTED, FORWARDED
    private boolean       isRead;
    private LocalDateTime createdAt;

    public ManagerNotification() {}

    public ManagerNotification(Employee manager, LeaveRequest leaveRequest,
                               String notificationType, boolean isRead) {
        this.manager = manager;
        this.leaveRequest = leaveRequest;
        this.notificationType = notificationType;
        this.isRead = isRead;
        this.createdAt = LocalDateTime.now();
    }

    // Getter ve Setter'lar
    public Long                getId()                      { return id; }
    public void                setId(Long v)                { this.id = v; }
    public Employee            getManager()                 { return manager; }
    public void                setManager(Employee v)       { this.manager = v; }
    public LeaveRequest        getLeaveRequest()            { return leaveRequest; }
    public void                setLeaveRequest(LeaveRequest v) { this.leaveRequest = v; }
    public String              getNotificationType()        { return notificationType; }
    public void                setNotificationType(String v){ this.notificationType = v; }
    public boolean             isRead()                     { return isRead; }
    public void                setRead(boolean v)           { this.isRead = v; }
    public LocalDateTime       getCreatedAt()               { return createdAt; }
    public void                setCreatedAt(LocalDateTime v){ this.createdAt = v; }

    @Override
    public String toString() {
        return "[" + notificationType + "] " + leaveRequest.getEmployee().getFullName()
             + " - " + leaveRequest.getLeaveType()
             + " (" + (isRead ? "Read" : "Unread") + ")";
    }
}

