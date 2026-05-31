package com.example.hrms.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ShiftDto {

    private Long id;
    private String name;
    private LocalTime startTime;
    private LocalTime endTime;
    private int breakMinutes;
    private int graceMinutes;
    private String workType;
    private boolean active;
}
