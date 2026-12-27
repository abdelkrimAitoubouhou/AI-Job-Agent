package com.jobagent.application.dto;

import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

public record JobApplicationUpdateRequest(
    Long draftId,
    @Size(max = 10000) String notes,
    @Size(max = 500) String nextAction,
    LocalDateTime reminderAt
) {}
