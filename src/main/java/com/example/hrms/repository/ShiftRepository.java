package com.example.hrms.repository;

import com.example.hrms.entity.Shift;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ShiftRepository extends GenericRepository<Shift> {

    List<Shift> findByActiveTrue();

    List<Shift> findByActiveTrueOrderByStartTimeAscNameAsc();

    boolean existsByName(String name);

    List<Shift> findByWorkType(String workType);
}
