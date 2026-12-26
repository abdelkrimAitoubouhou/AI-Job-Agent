package com.jobagent.application.repository;

import com.jobagent.application.entity.ApplicationDraft;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ApplicationDraftRepository extends JpaRepository<ApplicationDraft, Long> {

    boolean existsByCandidateIdAndJobId(Long candidateId, Long jobId);

    @EntityGraph(attributePaths = {"candidate", "job.company"})
    Page<ApplicationDraft> findAllByCandidateIdOrderByUpdatedAtDesc(
        Long candidateId, Pageable pageable
    );

    @EntityGraph(attributePaths = {"candidate", "job.company"})
    Optional<ApplicationDraft> findByIdAndCandidateId(Long id, Long candidateId);
}
