package com.dhrms.recruitment_service.domain;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDate;

@Entity
@Table(name = "onboarding_file")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class OnboardingFile {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "proposal_id", nullable = false, unique = true)
    private RecruitmentProposal proposal;

    @Column(name = "created_employee_id")
    private Long createdEmployeeId;

    @Column(name = "created_date", nullable = false)
    private LocalDate createdDate;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    @Builder.Default
    private OnboardingStatus status = OnboardingStatus.IN_PROGRESS;

    @Column(name = "completed_steps", columnDefinition = "TEXT")
    private String completedSteps;
}