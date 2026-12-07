package com.example.notificationservice.Kafka.Event.LeaveEvent;

public record LeaveCancelledEvent(Long leaveId, Long employeeId, String reason) {}
