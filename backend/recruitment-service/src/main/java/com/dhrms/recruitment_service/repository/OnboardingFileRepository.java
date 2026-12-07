package com.dhrms.recruitment_service.repository;

import com.dhrms.recruitment_service.domain.OnboardingFile;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface OnboardingFileRepository extends JpaRepository<OnboardingFile, Long> {
    Optional<OnboardingFile> findByProposalId(Long proposalId);
    boolean existsByProposalId(Long proposalId);
}