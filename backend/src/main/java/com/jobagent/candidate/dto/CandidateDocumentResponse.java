
package com.jobagent.candidate.dto;

import com.jobagent.candidate.entity.CandidateDocument;
import com.jobagent.candidate.entity.enums.DocumentType;

import java.time.LocalDateTime;

public record CandidateDocumentResponse(
        Long id,
        String originalFilename,
        DocumentType documentType,
        String contentType,
        Long fileSize,
        LocalDateTime uploadedAt,
        Boolean active
) {
    public static CandidateDocumentResponse from(CandidateDocument document) {
        return new CandidateDocumentResponse(
                document.getId(),
                document.getOriginalFilename(),
                document.getDocumentType(),
                document.getContentType(),
                document.getFileSize(),
                document.getUploadedAt(),
                document.getActive()
        );
    }
}
