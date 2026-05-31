package com.example.hrms.service;

import com.example.hrms.common.dto.ServiceResponse;
import com.example.hrms.dto.LeaveRequestDto;
import com.example.hrms.entity.LeaveBalance;
import com.example.hrms.entity.LeaveRequest;
import com.example.hrms.entity.ManagerNotification;
import org.springframework.data.domain.Pageable;

import java.util.List;

public interface ILeaveService {

    ServiceResponse<LeaveRequestDto> findPage(Pageable pageable, String status, String keyword);

    LeaveRequest submit(LeaveRequest request);

    void approve(Long requestId, Long approverId);

    void reject(Long requestId, Long approverId, String reason);

    void cancel(Long requestId);

    void approveFirstLevel(Long requestId, Long managerId, String reason);

    void approveSecondLevel(Long requestId, Long hrManagerId, String reason);

    void rejectFirstLevel(Long requestId, Long managerId, String reason);

    void rejectSecondLevel(Long requestId, Long hrManagerId, String reason);

    List<LeaveRequest> getPending();

    List<LeaveRequest> getByEmployee(Long employeeId);

    List<LeaveBalance> getBalanceByEmployee(Long employeeId);

    List<ManagerNotification> getNotificationsForManager(Long managerId);

    void markNotificationRead(Long notificationId);

    ServiceResponse<LeaveRequestDto> createLeaveRequest(LeaveRequestDto dto, String role, Long empId);

    ServiceResponse<LeaveRequestDto> approveLeaveRequest(Long requestId, String action, String comments,
                                                          String role, Long approverId);

    List<LeaveRequest> getLeaveList(String role, Long empId);

    Long getHrDeptId();
}
