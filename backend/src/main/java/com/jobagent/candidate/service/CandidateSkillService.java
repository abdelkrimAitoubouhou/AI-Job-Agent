package com.jobagent.candidate.service;

import com.jobagent.candidate.dto.CandidateSkillRequest;
import com.jobagent.candidate.dto.CandidateSkillResponse;
import com.jobagent.candidate.entity.CandidateProfile;
import com.jobagent.candidate.entity.CandidateSkill;
import com.jobagent.candidate.mapper.CandidateSkillMapper;
import com.jobagent.candidate.repository.CandidateProfileRepository;
import com.jobagent.candidate.repository.CandidateSkillRepository;
import com.jobagent.common.exception.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import java.util.ArrayList;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class CandidateSkillService {

    private final CandidateProfileRepository profileRepository;
    private final CandidateSkillRepository skillRepository;
    private final CandidateSkillMapper mapper;

    public CandidateSkillResponse add(Long candidateId, CandidateSkillRequest request) {
        CandidateProfile candidate = profileRepository.findById(candidateId)
            .orElseThrow(() -> new ResourceNotFoundException(
                "Candidate not found: " + candidateId
            ));

        String normalizedName = request.name().trim();

        if (skillRepository.existsByCandidateIdAndNameIgnoreCase(candidateId, normalizedName)) {
            throw new IllegalArgumentException(
                "This skill already exists for this candidate."
            );
        }

        CandidateSkill skill = mapper.toEntity(request);
        skill.setName(normalizedName);
        skill.setCandidate(candidate);

        if (request.verifiedByCandidate() != null) {
            skill.setVerifiedByCandidate(request.verifiedByCandidate());
        }

        return mapper.toResponse(skillRepository.save(skill));
    }

    @Transactional(readOnly = true)
    public List<CandidateSkillResponse> getAll(Long candidateId) {
        if (!profileRepository.existsById(candidateId)) {
            throw new ResourceNotFoundException("Candidate not found: " + candidateId);
        }

        return skillRepository.findAllByCandidateId(candidateId).stream()
            .map(mapper::toResponse)
            .toList();
    }

    public void delete(Long candidateId, Long skillId) {
        CandidateSkill skill = skillRepository.findByIdAndCandidateId(skillId, candidateId)
            .orElseThrow(() -> new ResourceNotFoundException(
                "Skill not found for this candidate."
            ));
        skillRepository.delete(skill);
    }


    public List<CandidateSkillResponse> addConfirmedSkills(
            Long candidateId,
            List<CandidateSkillRequest> requests
    ) {
        CandidateProfile candidate = profileRepository.findById(candidateId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Candidate not found: " + candidateId
                ));

        List<CandidateSkillResponse> savedSkills = new ArrayList<>();

        for (CandidateSkillRequest request : requests) {

            String normalizedName = request.name().trim();

            if (skillRepository.existsByCandidateIdAndNameIgnoreCase(
                    candidateId, normalizedName)) {
                continue;
            }

            CandidateSkill skill = mapper.toEntity(request);

            skill.setName(normalizedName);
            skill.setCandidate(candidate);
            skill.setVerifiedByCandidate(true);

            savedSkills.add(
                    mapper.toResponse(skillRepository.save(skill))
            );
        }

        return savedSkills;
    }

}
