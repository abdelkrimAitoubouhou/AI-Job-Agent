
package com.jobagent.candidate.dto;

import java.util.List;
import java.util.Map;

public record CvSkillsExtractionResponse(
        Long candidateId,
        Long documentId,
        Map<String, List<String>> skills,
        int totalSkills
) {
    public static CvSkillsExtractionResponse from(
            Long candidateId,
            Long documentId,
            Map<String, List<String>> skills
    ) {
        int total = skills.values()
                .stream()
                .mapToInt(List::size)
                .sum();

        return new CvSkillsExtractionResponse(
                candidateId,
                documentId,
                skills,
                total
        );
    }
}
