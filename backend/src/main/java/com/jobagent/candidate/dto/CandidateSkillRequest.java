package com.jobagent.candidate.dto;

import com.jobagent.candidate.entity.enums.ProficiencyLevel;
import jakarta.validation.constraints.*;

public record CandidateSkillRequest(
    @NotBlank @Size(max = 100) String name,
    @Size(max = 50) String category,
    @NotNull ProficiencyLevel proficiencyLevel,
    @NotNull @Min(0) @Max(50) Integer yearsOfExperience,
    Boolean verifiedByCandidate
) {}
