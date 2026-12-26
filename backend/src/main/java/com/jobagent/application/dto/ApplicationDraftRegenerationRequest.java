package com.jobagent.application.dto;

import jakarta.validation.constraints.Pattern;

public record ApplicationDraftRegenerationRequest(
    @Pattern(regexp = "(?i)^(fr|en)$", message = "Language must be fr or en")
    String language
) {}
