package com.example.leaveservice.Entity;

import com.example.leaveservice.Entity.Enums.LeaveStatus;
import com.example.leaveservice.Entity.Enums.LeaveType;
import jakarta.persistence.*;
import lombok.*;


import java.time.LocalDate;

@Entity
@Table(name = "leave_request")
@Getter
@Setter
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class LeaveRequest {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long employeeId;

    private LocalDate requestDate;

    private LocalDate startDate;

    private LocalDate endDate;

    @Enumerated(EnumType.STRING)
    private LeaveType leaveType;

    private String reason;

    @Enumerated(EnumType.STRING)
    private LeaveStatus status;

    private LocalDate decisionDate;

    private String decisionComment;

    private Long validatedByEmployeeId;

    @Version
    private Long version;
}