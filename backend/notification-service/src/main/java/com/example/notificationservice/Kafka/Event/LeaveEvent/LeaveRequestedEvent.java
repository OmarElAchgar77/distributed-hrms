package com.example.notificationservice.Kafka.Event.LeaveEvent;


import com.example.notificationservice.Kafka.Event.Enums.LeaveType;

import java.time.LocalDate;

public record LeaveRequestedEvent(Long leaveId, Long employeeId, LeaveType leaveType, LocalDate startDate, LocalDate endDate) {}
