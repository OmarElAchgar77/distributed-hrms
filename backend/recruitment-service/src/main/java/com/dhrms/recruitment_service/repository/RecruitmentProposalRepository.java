package com.dhrms.recruitment_service.repository;

import com.dhrms.recruitment_service.domain.RecruitmentProposal;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface RecruitmentProposalRepository extends JpaRepository<RecruitmentProposal, Long> {
    Optional<RecruitmentProposal> findByApplicationId(Long applicationId);
    boolean existsByApplicationId(Long applicationId);
}