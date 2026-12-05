package com.hrms.payroll.entity;

import jakarta.persistence.*;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "payroll_absences",
       uniqueConstraints = @UniqueConstraint(
               name = "uk_payroll_absence_source",
               columnNames = {"source_type", "source_record_id"}))
public class PayrollAbsence {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "source_type", nullable = false, length = 20)
    private String sourceType;

    @Column(name = "source_record_id", nullable = false, length = 100)
    private String sourceRecordId;

    @Column(name = "source_event_id", nullable = false, unique = true)
    private UUID sourceEventId;

    @Column(name = "source_occurred_at", nullable = false)
    private Instant sourceOccurredAt;

    // Nullable only for cancellation tombstones received before the original approval/validation event.
    @Column(name = "employee_id")
    private Long employeeId;

    @Column(name = "start_date")
    private LocalDate startDate;

    @Column(name = "end_date")
    private LocalDate endDate;

    @Column(nullable = false)
    private boolean paid;

    @Column(name = "deduction_eligible", nullable = false)
    private boolean deductionEligible;

    @Column(nullable = false)
    private boolean active = true;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected PayrollAbsence() { }

    public PayrollAbsence(String sourceType, String sourceRecordId, UUID sourceEventId,
                          Instant sourceOccurredAt, Long employeeId, LocalDate startDate, LocalDate endDate,
                          boolean paid, boolean deductionEligible, boolean active) {
        this.sourceType = sourceType;
        this.sourceRecordId = sourceRecordId;
        this.sourceEventId = sourceEventId;
        this.sourceOccurredAt = sourceOccurredAt;
        this.employeeId = employeeId;
        this.startDate = startDate;
        this.endDate = endDate;
        this.paid = paid;
        this.deductionEligible = deductionEligible;
        this.active = active;
        this.updatedAt = Instant.now();
    }

    public boolean updateFromEvent(UUID eventId, Instant occurredAt, Long employeeId,
                                   LocalDate startDate, LocalDate endDate,
                                   boolean paid, boolean deductionEligible, boolean active) {
        if (sourceOccurredAt != null && !occurredAt.isAfter(sourceOccurredAt)) return false;
        this.sourceEventId = eventId;
        this.sourceOccurredAt = occurredAt;
        this.employeeId = employeeId;
        this.startDate = startDate;
        this.endDate = endDate;
        this.paid = paid;
        this.deductionEligible = deductionEligible;
        this.active = active;
        this.updatedAt = Instant.now();
        return true;
    }

    public boolean deactivate(UUID eventId, Instant occurredAt) {
        if (sourceOccurredAt != null && !occurredAt.isAfter(sourceOccurredAt)) return false;
        this.sourceEventId = eventId;
        this.sourceOccurredAt = occurredAt;
        this.active = false;
        this.updatedAt = Instant.now();
        return true;
    }

    @PrePersist
    @PreUpdate
    void touch() { updatedAt = Instant.now(); }

    public Long getEmployeeId() { return employeeId; }
    public LocalDate getStartDate() { return startDate; }
    public LocalDate getEndDate() { return endDate; }
    public boolean isPaid() { return paid; }
    public boolean isDeductionEligible() { return deductionEligible; }
    public boolean isActive() { return active; }
    public Instant getSourceOccurredAt() { return sourceOccurredAt; }
}
