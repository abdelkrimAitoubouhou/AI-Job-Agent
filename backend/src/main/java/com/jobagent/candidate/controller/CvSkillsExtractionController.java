
package com.jobagent.candidate.controller;

import com.jobagent.candidate.dto.CvSkillsExtractionResponse;
import com.jobagent.candidate.service.CvParserService;
import com.jobagent.candidate.service.CvSkillsExtractionService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/candidates/{candidateId}/documents")
@RequiredArgsConstructor
public class CvSkillsExtractionController {

    private final CvParserService cvParserService;
    private final CvSkillsExtractionService extractionService;

    @PostMapping("/{documentId}/extract-skills")
    public ResponseEntity<CvSkillsExtractionResponse> extractSkills(
            @PathVariable Long candidateId,
            @PathVariable Long documentId
    ) {
        String cvText = cvParserService.extractText(
                candidateId, documentId
        );

        var skills = extractionService.extractSkills(cvText);

        return ResponseEntity.ok(
                CvSkillsExtractionResponse.from(
                        candidateId, documentId, skills
                )
        );
    }
}
