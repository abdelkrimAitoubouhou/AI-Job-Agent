
package com.jobagent.candidate.dto;

public record CvParsingResponse(
        Long candidateId,
        Long documentId,
        String extractedText,
        int characterCount
) {

    public static CvParsingResponse from(
            Long candidateId,
            Long documentId,
            String extractedText
    ) {
        return new CvParsingResponse(
                candidateId,
                documentId,
                extractedText,
                extractedText.length()
        );
    }
}
