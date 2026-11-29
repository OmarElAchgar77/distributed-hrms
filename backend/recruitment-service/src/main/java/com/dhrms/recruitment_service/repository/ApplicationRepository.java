package com.dhrms.recruitment_service.repository;

import com.dhrms.recruitment_service.domain.Application;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ApplicationRepository extends JpaRepository<Application, Long> {
    List<Application> findByCandidateId(Long candidateId);
    boolean existsByCandidateIdAndJobOfferId(Long candidateId, Long jobOfferId);
}