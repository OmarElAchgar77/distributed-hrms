package com.example.notificationservice.Kafka.Event.LeaveEvent;

import java.time.LocalDate;

public record LeaveApprovedEvent(Long leaveId, Long employeeId, Long validatorId, LocalDate startDate, LocalDate endDate) {}
