package com.jobagent.job.repository;

import com.jobagent.job.entity.Job;
import com.jobagent.job.entity.enums.JobStatus;
import com.jobagent.job.entity.enums.JobType;
import com.jobagent.job.entity.enums.WorkMode;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface JobRepository extends JpaRepository<Job, Long> {

    boolean existsBySourceUrl(String sourceUrl);

    boolean existsBySourceUrlAndIdNot(String sourceUrl, Long id);

    Optional<Job> findBySourceUrl(String sourceUrl);

    List<Job> findAllByStatusAndExpiresAtBefore(JobStatus status, LocalDate date);

    @Query(
        value = """
            SELECT DISTINCT j FROM Job j
            JOIN j.company c
            WHERE (:q IS NULL OR
                LOWER(j.title) LIKE LOWER(CONCAT('%', :q, '%')) OR
                LOWER(j.description) LIKE LOWER(CONCAT('%', :q, '%')) OR
                LOWER(c.name) LIKE LOWER(CONCAT('%', :q, '%')))
            AND (:companyId IS NULL OR c.id = :companyId)
            AND (:location IS NULL OR LOWER(j.location) LIKE LOWER(CONCAT('%', :location, '%')))
            AND (:jobType IS NULL OR j.jobType = :jobType)
            AND (:workMode IS NULL OR j.workMode = :workMode)
            AND (:status IS NULL OR j.status = :status)
            AND (:skill IS NULL OR EXISTS (
                SELECT skillValue FROM Job j2 JOIN j2.requiredSkills skillValue
                WHERE j2.id = j.id AND LOWER(skillValue) = LOWER(:skill)
            ))
            """,
        countQuery = """
            SELECT COUNT(DISTINCT j.id) FROM Job j
            JOIN j.company c
            WHERE (:q IS NULL OR
                LOWER(j.title) LIKE LOWER(CONCAT('%', :q, '%')) OR
                LOWER(j.description) LIKE LOWER(CONCAT('%', :q, '%')) OR
                LOWER(c.name) LIKE LOWER(CONCAT('%', :q, '%')))
            AND (:companyId IS NULL OR c.id = :companyId)
            AND (:location IS NULL OR LOWER(j.location) LIKE LOWER(CONCAT('%', :location, '%')))
            AND (:jobType IS NULL OR j.jobType = :jobType)
            AND (:workMode IS NULL OR j.workMode = :workMode)
            AND (:status IS NULL OR j.status = :status)
            AND (:skill IS NULL OR EXISTS (
                SELECT skillValue FROM Job j2 JOIN j2.requiredSkills skillValue
                WHERE j2.id = j.id AND LOWER(skillValue) = LOWER(:skill)
            ))
            """
    )
    Page<Job> search(
        @Param("q") String q,
        @Param("companyId") Long companyId,
        @Param("location") String location,
        @Param("jobType") JobType jobType,
        @Param("workMode") WorkMode workMode,
        @Param("status") JobStatus status,
        @Param("skill") String skill,
        Pageable pageable
    );
}
