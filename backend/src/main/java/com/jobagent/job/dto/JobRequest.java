package com.jobagent.job.dto;

import com.jobagent.job.entity.enums.JobStatus;
import com.jobagent.job.entity.enums.JobType;
import com.jobagent.job.entity.enums.WorkMode;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Set;

public record JobRequest(
    @NotBlank(message = "Job title is required")
    @Size(max = 200)
    String title,

    @NotBlank(message = "Job description is required")
    String description,

    @NotNull(message = "Company ID is required")
    @Positive
    Long companyId,

    @Size(max = 150)
    String location,

    @NotNull
    JobType jobType,

    @NotNull
    WorkMode workMode,

    JobStatus status,

    @DecimalMin(value = "0.0", inclusive = true)
    @Digits(integer = 10, fraction = 2)
    BigDecimal salaryMin,

    @DecimalMin(value = "0.0", inclusive = true)
    @Digits(integer = 10, fraction = 2)
    BigDecimal salaryMax,

    @Pattern(regexp = "^[A-Z]{3}$", message = "Currency must be a 3-letter ISO code")
    String salaryCurrency,

    Set<@NotBlank @Size(max = 100) String> requiredSkills,

    @Size(max = 100)
    String sourceName,

    @Size(max = 1000)
    @Pattern(regexp = "^(https?://).+", message = "Source URL must start with http:// or https://")
    String sourceUrl,

    LocalDateTime publishedAt,

    LocalDate expiresAt
) {}
