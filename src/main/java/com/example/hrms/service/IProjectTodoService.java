package com.example.hrms.service;

import com.example.hrms.dto.CreateTodoForm;
import com.example.hrms.dto.ProjectTodoDto;

import java.util.List;
import java.util.Map;

public interface IProjectTodoService {

    void createTodo(Long projectId, CreateTodoForm form, Long actorEmpId);

    void updateStatus(Long projectId, Long todoId, String status, Long actorEmpId);

    List<ProjectTodoDto> getTodosForProject(Long projectId, Long viewerEmpId);

    Map<String, Long> getProgressCounts(Long projectId);
}
