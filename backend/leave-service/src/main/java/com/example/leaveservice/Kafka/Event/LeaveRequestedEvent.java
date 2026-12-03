package com.example.leaveservice.Kafka.Event;

import com.example.leaveservice.Entity.Enums.LeaveType;

import java.time.LocalDate;

public record LeaveRequestedEvent(Long leaveId, Long employeeId, LeaveType leaveType, LocalDate startDate, LocalDate endDate) {}
