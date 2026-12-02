package com.dhrms.recruitment_service.repository;

import com.dhrms.recruitment_service.domain.Interview;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface InterviewRepository extends JpaRepository<Interview, Long> {
    List<Interview> findByApplicationIdOrderByInterviewDateAscInterviewTimeAsc(Long applicationId);
    boolean existsByApplicationIdAndResultIsNull(Long applicationId);
}