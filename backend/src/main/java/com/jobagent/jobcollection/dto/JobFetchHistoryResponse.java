package com.jobagent.jobcollection.dto;

import com.jobagent.jobcollection.entity.JobFetchHistory;

import java.time.LocalDateTime;

public record JobFetchHistoryResponse(
        Long id,
        Long sourceId,
        String sourceName,
        LocalDateTime startedAt,
        LocalDateTime finishedAt,
        int fetchedCount,
        int createdCount,
        int updatedCount,
        int duplicateCount,
        int failedCount,
        String status,
        String errorMessage
) {
    public static JobFetchHistoryResponse from(JobFetchHistory h) {
        return new JobFetchHistoryResponse(
                h.getId(),
                h.getJobSource().getId(),
                h.getJobSource().getName(),
                h.getStartedAt(),
                h.getFinishedAt(),
                h.getFetchedCount(),
                h.getCreatedCount(),
                h.getUpdatedCount(),
                h.getDuplicateCount(),
                h.getFailedCount(),
                h.getStatus(),
                h.getErrorMessage()
        );
    }
}
