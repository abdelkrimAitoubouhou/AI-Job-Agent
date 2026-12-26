package com.jobagent.application.dto;

import com.jobagent.application.entity.ApplicationDraft;

import java.time.LocalDateTime;

public record ApplicationDraftResponse(
    Long id,
    Long candidateId,
    Long jobId,
    String jobTitle,
    String companyName,
    Long sourceCvId,
    String sourceCvFilename,
    String language,
    String tailoredResume,
    String coverLetter,
    LocalDateTime generatedAt,
    LocalDateTime updatedAt
) {
    public static ApplicationDraftResponse from(ApplicationDraft draft) {
        return new ApplicationDraftResponse(
            draft.getId(),
            draft.getCandidate().getId(),
            draft.getJob().getId(),
            draft.getJob().getTitle(),
            draft.getJob().getCompany().getName(),
            draft.getSourceCvId(),
            draft.getSourceCvFilename(),
            draft.getLanguage(),
            draft.getTailoredResume(),
            draft.getCoverLetter(),
            draft.getGeneratedAt(),
            draft.getUpdatedAt()
        );
    }
}
