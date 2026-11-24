package com.example.leaveservice.Entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalTime;

@Entity
@Table(name = "attendance",
        uniqueConstraints = @UniqueConstraint(columnNames = {"employee_id", "date"}))
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Attendance {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "employee_id", nullable = false)
    private Long employeeId;

    @Column(nullable = false)
    private LocalDate date;

    private LocalTime checkInTime;

    private LocalTime checkOutTime;

    /** Work duration in hours */
    private Double workDuration;

    // OPTIMISTIC LOCKING
    @Version
    private Long version;

    @PrePersist @PreUpdate
    void calculateDuration() {
        if (checkInTime != null && checkOutTime != null) {
            this.workDuration = Duration.between(checkInTime, checkOutTime).toMinutes() / 60.0;
        }
    }
}