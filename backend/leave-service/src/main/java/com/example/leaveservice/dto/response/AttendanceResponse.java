package com.example.leaveservice.dto.response;

import java.time.LocalDate;
import java.time.LocalTime;

public record AttendanceResponse(
        Long id,
        Long employeeId,
        LocalDate date,
        LocalTime checkInTime,
        LocalTime checkOutTime,
        Double workDuration
) {
}