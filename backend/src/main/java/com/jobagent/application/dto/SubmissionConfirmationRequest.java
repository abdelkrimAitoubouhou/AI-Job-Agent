package com.jobagent.application.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record SubmissionConfirmationRequest(
    @NotNull Boolean confirmed,
    @Size(max = 2000) String note
) {}
