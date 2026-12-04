package com.example.notificationservice.Kafka.Event.LeaveEvent;


import com.example.notificationservice.Kafka.Event.Enums.LeaveType;

public record LeaveBalanceUpdatedEvent(Long employeeId, LeaveType leaveType, Double previousBalance, Double newBalance) {}
