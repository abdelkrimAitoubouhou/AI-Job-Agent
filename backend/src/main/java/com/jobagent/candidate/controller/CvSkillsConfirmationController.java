
package com.jobagent.candidate.controller;

import com.jobagent.candidate.dto.CandidateSkillResponse;
import com.jobagent.candidate.dto.CvSkillsConfirmationRequest;
import com.jobagent.candidate.dto.CvSkillsConfirmationResponse;
import com.jobagent.candidate.service.CandidateSkillService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/candidates/{candidateId}/skills")
@RequiredArgsConstructor
public class CvSkillsConfirmationController {

    private final CandidateSkillService skillService;

    @PostMapping("/confirm-from-cv")
    public ResponseEntity<CvSkillsConfirmationResponse> confirmSkills(
            @PathVariable Long candidateId,
            @Valid @RequestBody CvSkillsConfirmationRequest request
    ) {

        List<CandidateSkillResponse> savedSkills =
                skillService.addConfirmedSkills(
                        candidateId,
                        request.skills()
                );

        List<String> duplicateSkills = request.skills()
                .stream()
                .map(skill -> skill.name().trim())
                .filter(name -> skillService.getAll(candidateId)
                        .stream()
                        .anyMatch(saved -> saved.name()
                                .equalsIgnoreCase(name)))
                .filter(name -> savedSkills.stream()
                        .noneMatch(saved -> saved.name()
                                .equalsIgnoreCase(name)))
                .distinct()
                .toList();

        int skippedDuplicates =
                request.skills().size() - savedSkills.size();

        CvSkillsConfirmationResponse response =
                new CvSkillsConfirmationResponse(
                        savedSkills.size(),
                        skippedDuplicates,
                        savedSkills,
                        duplicateSkills
                );

        return ResponseEntity.ok(response);
    }
}
