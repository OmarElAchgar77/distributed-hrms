package com.dhrms.recruitment_service.domain;

import jakarta.persistence.*;
import lombok.*;
import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "recruitment_proposal")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class RecruitmentProposal {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "application_id", nullable = false, unique = true)
    private Application application;

    // BigDecimal pour l'argent, jamais double (accord d'équipe)
    @Column(name = "proposed_salary", nullable = false, precision = 12, scale = 2)
    private BigDecimal proposedSalary;

    @Column(name = "planned_start_date")
    private LocalDate plannedStartDate;

    @Column(name = "sent_date")
    private LocalDate sentDate;

    @Column(name = "response_date")
    private LocalDate responseDate;

    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private ProposalResponse response;
}