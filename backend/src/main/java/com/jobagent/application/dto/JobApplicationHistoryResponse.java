package com.jobagent.application.dto;

import com.jobagent.application.entity.JobApplicationStatus;
import com.jobagent.application.entity.JobApplicationStatusHistory;

import java.time.LocalDateTime;

public record JobApplicationHistoryResponse(
    Long id,
    JobApplicationStatus previousStatus,
    JobApplicationStatus newStatus,
    String note,
    LocalDateTime changedAt
) {
    public static JobApplicationHistoryResponse from(JobApplicationStatusHistory history) {
        return new JobApplicationHistoryResponse(
            history.getId(),
            history.getPreviousStatus(),
            history.getNewStatus(),
            history.getNote(),
            history.getChangedAt()
        );
    }
}
