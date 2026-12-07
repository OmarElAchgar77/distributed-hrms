package com.example.notificationservice.Entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;
import java.time.ZoneId;


@Entity
@Table(name = "audit_logs", indexes = {
        @Index(name = "idx_audit_entity", columnList = "entity_type, entity_id")
})
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class AuditLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String eventType; // ex: LEAVE_APPROVED, BALANCE_UPDATED

    @Column(name = "entity_type", nullable = false)
    private String entityType; // ex: LEAVE_REQUEST, LEAVE_BALANCE, ABSENCE, ATTENDANCE

    @Column(name = "entity_id", nullable = false)
    private Long entityId;

    @Column(name = "actor_id")
    private Long actorId; // employeeId ou validatorId

    @Column(columnDefinition = "TEXT")
    private String details; // Payload JSON complet de l'événement

    @Column(nullable = false, updatable = false)
    private LocalDateTime timestamp;

    @PrePersist
    void onCreate() {
        this.timestamp = LocalDateTime.now(ZoneId.of("Africa/Casablanca"));
    }
}
