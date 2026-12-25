package com.jobagent.jobcollection.dto;

import java.time.LocalDateTime;

public record JobFetchResult(
        Long sourceId,
        String sourceName,
        String status,
        int fetchedCount,
        int createdCount,
        int updatedCount,
        int duplicateCount,
        int failedCount,
        LocalDateTime startedAt,
        LocalDateTime finishedAt,
        String message
) {}
