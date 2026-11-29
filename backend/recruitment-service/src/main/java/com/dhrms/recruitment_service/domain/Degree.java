package com.dhrms.recruitment_service.domain;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "degree")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Degree {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "candidate_id", nullable = false)
    private Candidate candidate;

    @Column(nullable = false, length = 200)
    private String title;

    @Column(length = 200)
    private String institution;

    @Column(name = "graduation_year")
    private Integer graduationYear;
}