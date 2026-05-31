package hrms.domain;

import java.time.LocalDateTime;

public class LeaveApprovalWorkflow {

    private Long          id;
    private LeaveRequest  leaveRequest;
    private Employee      approver;
    private int           approvalLevel;    // 1 veya 2
    private String        action;           // APPROVED, REJECTED, FORWARDED
    private String        reason;           // Opsiyonel red/onay gerekcesi
    private LocalDateTime createdAt;

    public LeaveApprovalWorkflow() {}

    public LeaveApprovalWorkflow(LeaveRequest leaveRequest, Employee approver,
                                 int approvalLevel, String action, String reason) {
        this.leaveRequest = leaveRequest;
        this.approver = approver;
        this.approvalLevel = approvalLevel;
        this.action = action;
        this.reason = reason;
        this.createdAt = LocalDateTime.now();
    }

    // Getter ve Setter'lar
    public Long                getId()                      { return id; }
    public void                setId(Long v)                { this.id = v; }
    public LeaveRequest        getLeaveRequest()            { return leaveRequest; }
    public void                setLeaveRequest(LeaveRequest v) { this.leaveRequest = v; }
    public Employee            getApprover()                { return approver; }
    public void                setApprover(Employee v)      { this.approver = v; }
    public int                 getApprovalLevel()           { return approvalLevel; }
    public void                setApprovalLevel(int v)      { this.approvalLevel = v; }
    public String              getAction()                  { return action; }
    public void                setAction(String v)          { this.action = v; }
    public String              getReason()                  { return reason; }
    public void                setReason(String v)          { this.reason = v; }
    public LocalDateTime       getCreatedAt()               { return createdAt; }
    public void                setCreatedAt(LocalDateTime v){ this.createdAt = v; }

    @Override
    public String toString() {
        return "[Level " + approvalLevel + "] " + approver.getFullName()
             + " - " + action + " (" + createdAt + ")";
    }
}

