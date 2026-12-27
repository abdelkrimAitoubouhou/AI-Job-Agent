package com.jobagent.application.repository;

import com.jobagent.application.entity.JobApplication;
import com.jobagent.application.entity.JobApplicationStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.Optional;

public interface JobApplicationRepository extends JpaRepository<JobApplication, Long> {

    boolean existsByCandidateIdAndJobId(Long candidateId, Long jobId);

    long countByCandidateIdAndStatus(Long candidateId, JobApplicationStatus status);

    long countByCandidateIdAndReminderAtIsNotNullAndReminderAtLessThanEqual(
        Long candidateId, LocalDateTime now
    );

    @EntityGraph(attributePaths = {"candidate", "job", "job.company", "draft"})
    Page<JobApplication> findAllByCandidateIdAndStatus(
        Long candidateId, JobApplicationStatus status, Pageable pageable
    );

    @EntityGraph(attributePaths = {"candidate", "job", "job.company", "draft"})
    Page<JobApplication> findAllByCandidateId(Long candidateId, Pageable pageable);

    @EntityGraph(attributePaths = {"candidate", "job", "job.company", "draft"})
    Optional<JobApplication> findByIdAndCandidateId(Long id, Long candidateId);

    @EntityGraph(attributePaths = {"candidate", "job", "job.company", "draft"})
    Page<JobApplication> findAllByCandidateIdAndReminderAtIsNotNullAndReminderAtLessThanEqual(
        Long candidateId, LocalDateTime now, Pageable pageable
    );
}
