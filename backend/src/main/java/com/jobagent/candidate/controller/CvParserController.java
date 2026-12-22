
package com.jobagent.candidate.controller;

import com.jobagent.candidate.dto.CvParsingResponse;
import com.jobagent.candidate.service.CvParserService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/candidates/{candidateId}/documents")
@RequiredArgsConstructor
public class CvParserController {

    private final CvParserService cvParserService;

    @PostMapping("/{documentId}/parse")
    public ResponseEntity<CvParsingResponse> parseCv(
            @PathVariable Long candidateId,
            @PathVariable Long documentId
    ) {
        String extractedText = cvParserService.extractText(
                candidateId,
                documentId
        );

        return ResponseEntity.ok(
                CvParsingResponse.from(
                        candidateId,
                        documentId,
                        extractedText
                )
        );
    }
}
