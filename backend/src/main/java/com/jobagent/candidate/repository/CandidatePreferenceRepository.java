package com.jobagent.candidate.repository;

import com.jobagent.candidate.entity.CandidatePreference;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface CandidatePreferenceRepository extends JpaRepository<CandidatePreference, Long> {
    Optional<CandidatePreference> findByCandidateId(Long candidateId);
}
