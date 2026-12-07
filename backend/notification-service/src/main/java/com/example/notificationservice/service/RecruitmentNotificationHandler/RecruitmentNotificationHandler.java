package com.example.notificationservice.service.RecruitmentNotificationHandler;

import com.example.notificationservice.Kafka.Event.RecruitmentEventEnvelope.ApplicationAcceptedPayload;
import com.example.notificationservice.Kafka.Event.RecruitmentEventEnvelope.ApplicationStatusChangedPayload;
import com.example.notificationservice.Kafka.Event.RecruitmentEventEnvelope.ApplicationSubmittedPayload;

public interface RecruitmentNotificationHandler {

    void onApplicationSubmitted(ApplicationSubmittedPayload payload);

    void onApplicationStatusChanged(ApplicationStatusChangedPayload payload);

    void onApplicationAccepted(ApplicationAcceptedPayload payload);

}
