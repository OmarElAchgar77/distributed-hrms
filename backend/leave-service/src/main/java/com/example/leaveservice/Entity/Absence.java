package com.example.leaveservice.Entity;

import com.example.leaveservice.Entity.Enums.AbsenceType;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;

@Entity
@Table(name = "absence")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Absence {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "employee_id", nullable = false)
    private Long employeeId;

    @Column(nullable = false)
    private LocalDate startDate;

    @Column(nullable = false)
    private LocalDate endDate;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private AbsenceType absenceType;

    private String justification;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "leave_request_id", unique = true)
    @ToString.Exclude
    private LeaveRequest leaveRequest;
}