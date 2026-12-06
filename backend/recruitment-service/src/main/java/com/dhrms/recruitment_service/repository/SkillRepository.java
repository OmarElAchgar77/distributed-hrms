package com.dhrms.recruitment_service.repository;

import com.dhrms.recruitment_service.domain.Skill;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface SkillRepository extends JpaRepository<Skill, Long> {
    Optional<Skill> findByLabel(String label);
}