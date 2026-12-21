package com.jobagent.candidate.service;

import com.jobagent.candidate.dto.CandidatePreferenceRequest;
import com.jobagent.candidate.dto.CandidatePreferenceResponse;
import com.jobagent.candidate.entity.CandidatePreference;
import com.jobagent.candidate.entity.CandidateProfile;
import com.jobagent.candidate.mapper.CandidatePreferenceMapper;
import com.jobagent.candidate.repository.CandidatePreferenceRepository;
import com.jobagent.candidate.repository.CandidateProfileRepository;
import com.jobagent.common.exception.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class CandidatePreferenceService {

    private final CandidateProfileRepository profileRepository;
    private final CandidatePreferenceRepository preferenceRepository;
    private final CandidatePreferenceMapper mapper;

    public CandidatePreferenceResponse save(
            Long candidateId, CandidatePreferenceRequest request) {

        CandidateProfile candidate = profileRepository.findById(candidateId)
            .orElseThrow(() -> new ResourceNotFoundException(
                "Candidate not found: " + candidateId
            ));

        CandidatePreference preference = preferenceRepository.findByCandidateId(candidateId)
            .orElseGet(() -> CandidatePreference.builder().candidate(candidate).build());

        mapper.updateEntity(request, preference);
        preference.setCandidate(candidate);

        if (request.remotePreference() != null) {
            preference.setRemotePreference(request.remotePreference());
        }

        return mapper.toResponse(preferenceRepository.save(preference));
    }

    @Transactional(readOnly = true)
    public CandidatePreferenceResponse getByCandidateId(Long candidateId) {
        if (!profileRepository.existsById(candidateId)) {
            throw new ResourceNotFoundException("Candidate not found: " + candidateId);
        }

        return preferenceRepository.findByCandidateId(candidateId)
            .map(mapper::toResponse)
            .orElseThrow(() -> new ResourceNotFoundException(
                "Preferences not found for candidate: " + candidateId
            ));
    }
}
