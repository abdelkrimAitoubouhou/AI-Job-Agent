package com.jobagent.application.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ApplicationDraftUpdateRequest(
    @NotBlank @Size(max = 50000) String tailoredResume,
    @NotBlank @Size(max = 15000) String coverLetter
) {}
