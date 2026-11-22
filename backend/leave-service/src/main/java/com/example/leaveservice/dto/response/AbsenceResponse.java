package com.example.leaveservice.dto.response;

import com.example.leaveservice.Entity.Enums.AbsenceType;

import java.time.LocalDate;

public record AbsenceResponse(
        Long id,
        Long employeeId,
        LocalDate startDate,
        LocalDate endDate,
        AbsenceType absenceType,
        String justification,
        Long leaveRequestId
) {}