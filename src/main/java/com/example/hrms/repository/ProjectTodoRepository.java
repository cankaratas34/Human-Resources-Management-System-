package com.example.hrms.repository;

import com.example.hrms.entity.ProjectTodo;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;

@Repository
public interface ProjectTodoRepository extends GenericRepository<ProjectTodo> {

    List<ProjectTodo> findByProjectIdOrderByTaskDateAsc(Long projectId);

    long countByProjectId(Long projectId);

    long countByProjectIdAndStatus(Long projectId, String status);

    List<ProjectTodo> findByStatusAndTaskDateBefore(String status, LocalDate date);
}
