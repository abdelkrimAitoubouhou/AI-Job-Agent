package com.jobagent.application.dto;

import com.jobagent.application.entity.JobApplicationStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record JobApplicationStatusRequest(
    @NotNull JobApplicationStatus status,
    @Size(max = 2000) String note
) {}
