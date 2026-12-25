package com.jobagent.job.dto;

import com.jobagent.job.entity.Job;
import com.jobagent.job.entity.enums.JobStatus;
import com.jobagent.job.entity.enums.JobType;
import com.jobagent.job.entity.enums.WorkMode;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Set;

public record JobResponse(
    Long id,
    String title,
    String description,
    Long companyId,
    String companyName,
    String location,
    JobType jobType,
    WorkMode workMode,
    JobStatus status,
    BigDecimal salaryMin,
    BigDecimal salaryMax,
    String salaryCurrency,
    Set<String> requiredSkills,
    String sourceName,
    String sourceUrl,
    LocalDateTime publishedAt,
    LocalDate expiresAt,
    LocalDateTime createdAt,
    LocalDateTime updatedAt
) {
    public static JobResponse from(Job job) {
        return new JobResponse(
            job.getId(),
            job.getTitle(),
            job.getDescription(),
            job.getCompany().getId(),
            job.getCompany().getName(),
            job.getLocation(),
            job.getJobType(),
            job.getWorkMode(),
            job.getStatus(),
            job.getSalaryMin(),
            job.getSalaryMax(),
            job.getSalaryCurrency(),
            Set.copyOf(job.getRequiredSkills()),
            job.getSourceName(),
            job.getSourceUrl(),
            job.getPublishedAt(),
            job.getExpiresAt(),
            job.getCreatedAt(),
            job.getUpdatedAt()
        );
    }
}
