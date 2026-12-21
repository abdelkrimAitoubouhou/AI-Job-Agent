package com.jobagent.candidate.service;

import com.jobagent.candidate.dto.CandidateProfileRequest;
import com.jobagent.candidate.dto.CandidateProfileResponse;
import com.jobagent.candidate.entity.CandidateProfile;
import com.jobagent.candidate.mapper.CandidateProfileMapper;
import com.jobagent.candidate.repository.CandidateProfileRepository;
import com.jobagent.common.exception.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class CandidateProfileService {

    private final CandidateProfileRepository repository;
    private final CandidateProfileMapper mapper;

    public CandidateProfileResponse create(CandidateProfileRequest request) {
        String email = request.email().trim();
        if (repository.existsByEmailIgnoreCase(email)) {
            throw new IllegalArgumentException("A candidate with this email already exists.");
        }

        CandidateProfile candidate = mapper.toEntity(request);
        candidate.setEmail(email.toLowerCase());
        candidate.setFirstName(request.firstName().trim());
        candidate.setLastName(request.lastName().trim());

        return mapper.toResponse(repository.save(candidate));
    }

    @Transactional(readOnly = true)
    public CandidateProfileResponse getById(Long id) {
        return mapper.toResponse(findCandidate(id));
    }

    public CandidateProfileResponse update(Long id, CandidateProfileRequest request) {
        CandidateProfile candidate = findCandidate(id);
        String email = request.email().trim();

        repository.findByEmailIgnoreCase(email)
            .filter(existing -> !existing.getId().equals(id))
            .ifPresent(existing -> {
                throw new IllegalArgumentException(
                    "This email is already used by another candidate."
                );
            });

        mapper.updateEntity(request, candidate);
        candidate.setEmail(email.toLowerCase());

        return mapper.toResponse(repository.save(candidate));
    }

    public void delete(Long id) {
        repository.delete(findCandidate(id));
    }

    private CandidateProfile findCandidate(Long id) {
        return repository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException(
                "Candidate not found with id: " + id
            ));
    }
}
