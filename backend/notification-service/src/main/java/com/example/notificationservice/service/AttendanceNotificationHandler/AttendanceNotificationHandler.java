package com.example.notificationservice.service.AttendanceNotificationHandler;

import com.example.notificationservice.Kafka.Event.LeaveEvent.AbsenceRecordedEvent;

public interface AttendanceNotificationHandler {
    void onAbsenceRecorded(AbsenceRecordedEvent event);
}
