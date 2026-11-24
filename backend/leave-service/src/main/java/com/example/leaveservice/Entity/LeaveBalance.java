package com.example.leaveservice.Entity;

import jakarta.persistence.*;
import lombok.*;

import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "leave_balance",
        uniqueConstraints = @UniqueConstraint(columnNames = {"employee_id", "leave_year"}))
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class LeaveBalance {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "employee_id", nullable = false)
    private Long employeeId;

    @Column(name = "leave_year", nullable = false)
    private Integer year;

    @Column(nullable = false)
    private Double annualEntitlement;

    @Column(nullable = false)
    @Builder.Default
    private Double daysUsed = 0.0;

    //  L'OPTIMISTIC LOCKING
    @Version
    private Long version;

    @Column(nullable = false)
    private Double remainingBalance;

    @OneToMany(mappedBy = "leaveBalance", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private List<BalanceHistory> histories = new ArrayList<>();

    @PrePersist @PreUpdate
    void recalculate() {
        if (annualEntitlement != null && daysUsed != null) {
            this.remainingBalance = annualEntitlement - daysUsed;
        }
    }
}