package com.example.leaveservice.Kafka.Event;

public record LeaveCancelledEvent(Long leaveId, Long employeeId, String reason) {}
