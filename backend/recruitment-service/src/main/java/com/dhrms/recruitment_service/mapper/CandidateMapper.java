package com.dhrms.recruitment_service.mapper;

import com.dhrms.recruitment_service.domain.Candidate;
import com.dhrms.recruitment_service.domain.Skill;
import com.dhrms.recruitment_service.dto.CandidateResponse;
import com.dhrms.recruitment_service.dto.DegreeDto;
import com.dhrms.recruitment_service.dto.WorkExperienceDto;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Component
public class CandidateMapper {

    public CandidateResponse toResponse(Candidate c) {
        List<DegreeDto> degrees = c.getDegrees().stream()
                .map(d -> new DegreeDto(d.getId(), d.getTitle(), d.getInstitution(), d.getGraduationYear()))
                .toList();
        List<WorkExperienceDto> experiences = c.getWorkExperiences().stream()
                .map(w -> new WorkExperienceDto(w.getId(), w.getJobTitle(), w.getCompany(),
                        w.getStartDate(), w.getEndDate(), w.getDescription()))
                .toList();
        Set<String> skills = c.getSkills().stream().map(Skill::getLabel).collect(Collectors.toSet());

        return new CandidateResponse(c.getId(), c.getLastName(), c.getFirstName(), c.getEmail(),
                c.getPhone(), c.getEducation(),
                c.getCvUrl() != null, c.getCoverLetterUrl() != null,
                degrees, experiences, skills);
    }
}