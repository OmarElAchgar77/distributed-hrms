package com.dhrms.recruitment_service.repository;

import com.dhrms.recruitment_service.domain.Candidate;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface CandidateRepository extends JpaRepository<Candidate, Long> {
    Optional<Candidate> findByKeycloakId(String keycloakId);
    boolean existsByKeycloakId(String keycloakId);
}