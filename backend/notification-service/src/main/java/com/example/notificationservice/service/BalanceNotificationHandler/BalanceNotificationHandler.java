package com.example.notificationservice.service.BalanceNotificationHandler;

import com.example.notificationservice.Kafka.Event.LeaveEvent.LeaveBalanceUpdatedEvent;

public interface BalanceNotificationHandler {
    void onBalanceUpdated(LeaveBalanceUpdatedEvent event);
}
