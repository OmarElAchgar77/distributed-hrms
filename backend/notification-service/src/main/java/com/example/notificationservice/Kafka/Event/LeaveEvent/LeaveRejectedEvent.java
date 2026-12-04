package com.example.notificationservice.Kafka.Event.LeaveEvent;

public record LeaveRejectedEvent(Long leaveId, Long employeeId, Long validatorId, String reason) {}
