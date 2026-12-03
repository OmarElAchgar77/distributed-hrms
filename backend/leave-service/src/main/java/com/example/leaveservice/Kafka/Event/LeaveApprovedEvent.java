package com.example.leaveservice.Kafka.Event;

import java.time.LocalDate;

public record LeaveApprovedEvent(Long leaveId, Long employeeId, Long validatorId, LocalDate startDate, LocalDate endDate) {}
