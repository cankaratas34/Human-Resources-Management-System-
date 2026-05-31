package com.example.hrms.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "leave_approval_workflow",
        uniqueConstraints = @UniqueConstraint(columnNames = {"leave_request_id", "approver_id"}))
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class LeaveApprovalWorkflow extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "leave_request_id", nullable = false)
    private LeaveRequest leaveRequest;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "approver_id", nullable = false)
    private Employee approver;

    @Column(nullable = false, length = 20)
    private String status;

    @Column(length = 255)
    private String comments;

    @Column(name = "action_date")
    private LocalDateTime actionDate;

    @Version
    private Integer version;

    @PrePersist
    protected void onCreate() {
        if (actionDate == null) actionDate = LocalDateTime.now();
    }

    public String getAction() { return status; }
    public void setAction(String v) { this.status = v; }
    public String getNote() { return comments; }
    public void setNote(String v) { this.comments = v; }
    public LocalDateTime getCreatedAt() { return actionDate; }
    public void setCreatedAt(LocalDateTime v) { this.actionDate = v; }
}
