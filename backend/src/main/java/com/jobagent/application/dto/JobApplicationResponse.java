package com.jobagent.application.dto;

import com.jobagent.application.entity.JobApplication;
import com.jobagent.application.entity.JobApplicationStatus;

import java.time.LocalDateTime;

public record JobApplicationResponse(
    Long id,
    Long candidateId,
    Long jobId,
    String jobTitle,
    String companyName,
    String jobUrl,
    JobApplicationStatus status,
    Long draftId,
    String notes,
    String nextAction,
    LocalDateTime reminderAt,
    LocalDateTime submittedAt,
    LocalDateTime createdAt,
    LocalDateTime updatedAt
) {
    public static JobApplicationResponse from(JobApplication application) {
        return new JobApplicationResponse(
            application.getId(),
            application.getCandidate().getId(),
            application.getJob().getId(),
            application.getJob().getTitle(),
            application.getJob().getCompany().getName(),
            application.getJob().getSourceUrl(),
            application.getStatus(),
            application.getDraft() == null ? null : application.getDraft().getId(),
            application.getNotes(),
            application.getNextAction(),
            application.getReminderAt(),
            application.getSubmittedAt(),
            application.getCreatedAt(),
            application.getUpdatedAt()
        );
    }
}
