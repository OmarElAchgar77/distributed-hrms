package com.example.leaveservice.Kafka.Event;

import com.example.leaveservice.Entity.Enums.AbsenceType;

import java.time.LocalDate;

public record AbsenceRecordedEvent(Long absenceId, Long employeeId, LocalDate absenceDate, AbsenceType absenceType) {}

