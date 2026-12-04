package com.example.notificationservice.Kafka.Event.LeaveEvent;


import com.example.notificationservice.Kafka.Event.Enums.AbsenceType;

import java.time.LocalDate;

public record AbsenceRecordedEvent(Long absenceId, Long employeeId, LocalDate absenceDate, AbsenceType absenceType) {}

