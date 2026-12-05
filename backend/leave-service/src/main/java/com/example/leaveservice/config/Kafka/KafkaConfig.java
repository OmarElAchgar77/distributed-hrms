package com.example.leaveservice.config.Kafka;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

@Configuration
public class KafkaConfig {

    // Events liés aux demandes de congés
    @Bean
    public NewTopic leaveEventsTopic() {
        return TopicBuilder.name("hrms.leave.events")
                .partitions(3)
                .replicas(1)
                .build();
    }

    // Events liés aux soldes de congés
    @Bean
    public NewTopic leaveBalanceEventsTopic() {
        return TopicBuilder.name("hrms.leave-balance.events")
                .partitions(3)
                .replicas(1)
                .build();
    }

    // Events liés aux présences et absences
    @Bean
    public NewTopic attendanceEventsTopic() {
        return TopicBuilder.name("hrms.attendance.events")
                .partitions(3)
                .replicas(1)
                .build();
    }
}