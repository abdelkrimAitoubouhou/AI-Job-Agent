package com.jobagent.jobcollection.dto;

import com.jobagent.job.entity.enums.JobType;
import com.jobagent.job.entity.enums.WorkMode;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record JobImportRequest(
    @NotBlank @Size(max = 1000)
    @Pattern(regexp = "^https?://.+", message = "URL must start with http:// or https://")
    String url,
    @Size(max = 200) String title,
    @Size(max = 20000) String description,
    @Size(max = 150) String companyName,
    @Size(max = 150) String location,
    JobType jobType,
    WorkMode workMode
) {}
