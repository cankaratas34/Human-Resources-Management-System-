package com.example.hrms.repository;

import com.example.hrms.entity.Internship;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface InternshipRepository extends GenericRepository<Internship> {

    List<Internship> findByEmployeeId(Long employeeId);

    List<Internship> findByStatus(String status);

}
