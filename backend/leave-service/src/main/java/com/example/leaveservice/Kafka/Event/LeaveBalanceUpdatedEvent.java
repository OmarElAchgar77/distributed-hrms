package com.example.leaveservice.Kafka.Event;

import com.example.leaveservice.Entity.Enums.LeaveType;

public record LeaveBalanceUpdatedEvent(Long employeeId, LeaveType leaveType, Double previousBalance, Double newBalance) {}
