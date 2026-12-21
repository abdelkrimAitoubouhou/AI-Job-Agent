package com.jobagent.candidate.dto;

import com.jobagent.candidate.entity.enums.DocumentType;
import java.time.LocalDateTime;

public record CandidateDocumentResponse(
    Long id,
    Long candidateId,
    String originalFilename,
    DocumentType documentType,
    String contentType,
    Long fileSize,
    Boolean active,
    LocalDateTime uploadedAt
) {}
