
package com.jobagent.candidate.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.util.List;

public record CvSkillsConfirmationRequest(

        @NotEmpty(message = "At least one skill is required")
        List<@NotNull @Valid CandidateSkillRequest> skills

) {}
