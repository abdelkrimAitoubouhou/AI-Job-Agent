
package com.jobagent.candidate.dto;

import java.util.List;

public record CvSkillsConfirmationResponse(
        int savedCount,
        int skippedDuplicates,
        List<CandidateSkillResponse> savedSkills,
        List<String> duplicateSkills
) {}
