package com.dhrms.recruitment_service.service;

import com.dhrms.recruitment_service.domain.Skill;
import com.dhrms.recruitment_service.repository.SkillRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class SkillService {

    private final SkillRepository skillRepository;

    /** Retrouve chaque compétence par son libellé, ou la crée si elle n'existe pas. */
    @Transactional
    public Set<Skill> resolve(Set<String> labels) {
        Set<Skill> skills = new HashSet<>();
        if (labels == null) {
            return skills;
        }
        for (String raw : labels) {
            if (raw == null || raw.isBlank()) {
                continue;
            }
            String label = raw.trim();
            skills.add(skillRepository.findByLabel(label)
                    .orElseGet(() -> skillRepository.save(Skill.builder().label(label).build())));
        }
        return skills;
    }
}