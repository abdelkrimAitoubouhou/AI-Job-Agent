package com.jobagent.candidate.repository;

import com.jobagent.candidate.entity.CandidateSkill;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CandidateSkillRepository extends JpaRepository<CandidateSkill, Long> {
    List<CandidateSkill> findAllByCandidateId(Long candidateId);
    Optional<CandidateSkill> findByIdAndCandidateId(Long id, Long candidateId);
    boolean existsByCandidateIdAndNameIgnoreCase(Long candidateId, String name);
}
