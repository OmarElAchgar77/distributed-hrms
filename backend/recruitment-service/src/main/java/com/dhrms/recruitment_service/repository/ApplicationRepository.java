package com.dhrms.recruitment_service.repository;

import com.dhrms.recruitment_service.domain.Application;
import com.dhrms.recruitment_service.domain.ApplicationStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ApplicationRepository extends JpaRepository<Application, Long> {
    List<Application> findByCandidateIdOrderBySubmittedAtDesc(Long candidateId);
    Page<Application> findByStatus(ApplicationStatus status, Pageable pageable);
    boolean existsByCandidateIdAndJobOfferId(Long candidateId, Long jobOfferId);
}