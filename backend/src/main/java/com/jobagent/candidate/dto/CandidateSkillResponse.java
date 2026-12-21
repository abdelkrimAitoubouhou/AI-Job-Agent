package com.jobagent.candidate.dto;

import com.jobagent.candidate.entity.enums.ProficiencyLevel;

public record CandidateSkillResponse(
    Long id,
    Long candidateId,
    String name,
    String category,
    ProficiencyLevel proficiencyLevel,
    Integer yearsOfExperience,
    Boolean verifiedByCandidate
) {}
