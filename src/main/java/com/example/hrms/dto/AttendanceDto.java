package com.example.hrms.dto;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalTime;

@Data
@Builder
public class AttendanceDto {

    private Long id;
    private Long employeeId;
    private String employeeFullName;
    private LocalDate workDate;
    private LocalTime checkIn;
    private LocalTime checkOut;
    private String entryType;
    private String status;

    public String getWorkedHours() {
        if (checkIn == null || checkOut == null) {
            return "-";
        }
        long minutes = java.time.Duration.between(checkIn, checkOut).toMinutes();
        if (minutes < 0) {
            return "-";
        }
        return String.format("%dh %02dm", minutes / 60, minutes % 60);
    }
}
