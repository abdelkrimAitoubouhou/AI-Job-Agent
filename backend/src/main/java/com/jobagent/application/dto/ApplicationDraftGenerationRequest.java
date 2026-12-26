package com.jobagent.application.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

public record ApplicationDraftGenerationRequest(
    @NotNull Long jobId,
    @Pattern(regexp = "(?i)^(fr|en)$", message = "Language must be fr or en")
    String language
) {}
