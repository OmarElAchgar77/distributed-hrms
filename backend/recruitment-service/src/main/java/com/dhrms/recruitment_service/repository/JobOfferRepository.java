package com.dhrms.recruitment_service.repository;

import com.dhrms.recruitment_service.domain.JobOffer;
import com.dhrms.recruitment_service.domain.OfferStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface JobOfferRepository extends JpaRepository<JobOffer, Long> {
    Page<JobOffer> findByStatus(OfferStatus status, Pageable pageable);
}