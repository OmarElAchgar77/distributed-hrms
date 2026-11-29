package com.dhrms.recruitment_service.repository;

import com.dhrms.recruitment_service.domain.JobOffer;
import com.dhrms.recruitment_service.domain.OfferStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface JobOfferRepository extends JpaRepository<JobOffer, Long> {
    List<JobOffer> findByStatus(OfferStatus status);
}