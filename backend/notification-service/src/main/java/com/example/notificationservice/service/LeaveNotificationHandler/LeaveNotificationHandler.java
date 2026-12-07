package com.example.notificationservice.service.LeaveNotificationHandler;

import com.example.notificationservice.Kafka.Event.LeaveEvent.LeaveApprovedEvent;
import com.example.notificationservice.Kafka.Event.LeaveEvent.LeaveCancelledEvent;
import com.example.notificationservice.Kafka.Event.LeaveEvent.LeaveRejectedEvent;
import com.example.notificationservice.Kafka.Event.LeaveEvent.LeaveRequestedEvent;

public interface LeaveNotificationHandler {

    void onLeaveRequested(LeaveRequestedEvent event);

    void onLeaveApproved(LeaveApprovedEvent event);

    void onLeaveRejected(LeaveRejectedEvent event);

    void onLeaveCancelled(LeaveCancelledEvent event);
}
