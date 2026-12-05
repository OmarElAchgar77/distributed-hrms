package com.example.leaveservice.Entity;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;

@Entity
@Table(name = "balance_history")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class BalanceHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private LocalDate date;

    /** Balance change (negative = consumption) */
    @Column(nullable = false)
    private Double variation;

    private String reason;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    @JoinColumn(name = "leave_balance_id", nullable = false)
    @ToString.Exclude
    private LeaveBalance leaveBalance;
}