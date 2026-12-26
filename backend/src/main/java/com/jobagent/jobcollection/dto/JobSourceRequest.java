package com.jobagent.jobcollection.dto;

import com.jobagent.job.entity.enums.JobType;
import com.jobagent.job.entity.enums.WorkMode;
import com.jobagent.jobcollection.entity.JobSourceType;
import jakarta.validation.constraints.*;

public record JobSourceRequest(
    @NotBlank @Size(max=150) String name,
    @NotNull JobSourceType type,
    @NotBlank @Size(max=1000) @Pattern(regexp="^https?://.+", message="Source URL must start with http:// or https://") String sourceUrl,
    @Size(max=150) String location,
    Long defaultCompanyId,
    @NotNull JobType defaultJobType,
    @NotNull WorkMode defaultWorkMode,
    @Min(15) @Max(43200) Integer fetchIntervalMinutes,
    Boolean active
) {}
