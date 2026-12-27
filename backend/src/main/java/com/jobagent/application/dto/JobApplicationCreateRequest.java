package com.jobagent.application.dto;

import jakarta.validation.constraints.NotNull;

public record JobApplicationCreateRequest(
    @NotNull Long jobId
) {}
