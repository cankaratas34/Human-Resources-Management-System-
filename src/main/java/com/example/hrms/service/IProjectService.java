package com.example.hrms.service;

import com.example.hrms.common.dto.ServiceResponse;
import com.example.hrms.dto.CreateProjectForm;
import com.example.hrms.dto.ProjectDto;
import com.example.hrms.dto.ProjectMemberDto;
import com.example.hrms.entity.Project;
import com.example.hrms.entity.ProjectMember;
import org.springframework.data.domain.Pageable;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface IProjectService {

Project save(Project project);
    List<Project> getAll();
    List<Project> getActive();
    List<Project> getByDepartment(Long departmentId);
    Optional<Project> findById(Long id);
    void updateStatus(Long projectId, String status);
    ProjectMember addMember(Long projectId, Long employeeId, String assignedRole);
    void removeMember(Long projectId, Long employeeId);
    List<ProjectMember> getMembers(Long projectId);
    ServiceResponse<ProjectDto> findPage(String keyword, String status, Pageable pageable);
    ServiceResponse<ProjectDto> createProject(ProjectDto dto);
    ServiceResponse<ProjectDto> updateProject(Long id, ProjectDto dto);
    ServiceResponse<ProjectMemberDto> getProjectMembers(Long projectId);
    ServiceResponse<ProjectMemberDto> addProjectMember(Long projectId, ProjectMemberDto dto);
    ServiceResponse<ProjectMemberDto> removeProjectMember(Long projectId, Long employeeId);
    ServiceResponse<ProjectDto> toggleActive(Long id);

List<Project> getProjectsForRole(String role, Long empId, Long deptId);

    void createFromForm(CreateProjectForm form, Long actorEmpId, String actorRole);

    void changeProjectStatus(Long projectId, String status, LocalDate newEndDate);

    void extendProjectDeadline(Long projectId, LocalDate newEndDate);

    void addMemberWithAuth(Long projectId, Long empId, String actorRole, Long actorEmpId);

    void removeMemberWithAuth(Long projectId, Long empId, String actorRole, Long actorEmpId);

    boolean canManageProject(String role, Long empId, Project project);
}
