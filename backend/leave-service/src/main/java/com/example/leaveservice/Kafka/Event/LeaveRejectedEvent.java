package com.example.leaveservice.Kafka.Event;

public record LeaveRejectedEvent(Long leaveId, Long employeeId, Long validatorId, String reason) {}
