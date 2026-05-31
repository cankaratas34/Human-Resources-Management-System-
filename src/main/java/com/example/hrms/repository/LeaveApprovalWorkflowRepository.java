package com.example.hrms.repository;

import com.example.hrms.entity.LeaveApprovalWorkflow;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface LeaveApprovalWorkflowRepository extends GenericRepository<LeaveApprovalWorkflow> {

    List<LeaveApprovalWorkflow> findByLeaveRequestId(Long leaveRequestId);

    List<LeaveApprovalWorkflow> findByLeaveRequestIdOrderByCreatedAtAsc(Long leaveRequestId);

    List<LeaveApprovalWorkflow> findByApproverId(Long approverId);
}
