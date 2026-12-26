package com.jobagent.job.repository;

import com.jobagent.job.entity.Job;
import com.jobagent.job.entity.enums.JobStatus;
import com.jobagent.job.entity.enums.JobType;
import com.jobagent.job.entity.enums.WorkMode;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.Set;

public interface JobRepository extends JpaRepository<Job, Long> {

    boolean existsBySourceUrl(String sourceUrl);

    boolean existsBySourceUrlAndIdNot(String sourceUrl, Long id);

    Optional<Job> findBySourceUrl(String sourceUrl);

    List<Job> findAllByStatusAndExpiresAtBefore(JobStatus status, LocalDate date);

    @EntityGraph(attributePaths = {"company", "requiredSkills"})
    @Query("SELECT DISTINCT j FROM Job j WHERE j.status = :status")
    List<Job> findAllByStatus(@Param("status") JobStatus status);

    @EntityGraph(attributePaths = {"company", "requiredSkills"})
    @Query("SELECT DISTINCT j FROM Job j WHERE j.id = :jobId")
    Optional<Job> findWithCompanyAndSkillsById(@Param("jobId") Long jobId);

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
            AND (:filterByJobTypes = false OR j.jobType IN :jobTypes)
            AND (:workMode IS NULL OR j.workMode = :workMode)
            AND (:status IS NULL OR j.status = :status)
            AND (:salaryMin IS NULL OR COALESCE(j.salaryMax, j.salaryMin) >= :salaryMin)
            AND (:salaryMax IS NULL OR COALESCE(j.salaryMin, j.salaryMax) <= :salaryMax)
            AND (:salaryCurrency IS NULL OR j.salaryCurrency = :salaryCurrency)
            AND (:publishedAfter IS NULL OR j.publishedAt >= :publishedAfter)
            AND (:publishedBefore IS NULL OR j.publishedAt <= :publishedBefore)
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
            AND (:filterByJobTypes = false OR j.jobType IN :jobTypes)
            AND (:workMode IS NULL OR j.workMode = :workMode)
            AND (:status IS NULL OR j.status = :status)
            AND (:salaryMin IS NULL OR COALESCE(j.salaryMax, j.salaryMin) >= :salaryMin)
            AND (:salaryMax IS NULL OR COALESCE(j.salaryMin, j.salaryMax) <= :salaryMax)
            AND (:salaryCurrency IS NULL OR j.salaryCurrency = :salaryCurrency)
            AND (:publishedAfter IS NULL OR j.publishedAt >= :publishedAfter)
            AND (:publishedBefore IS NULL OR j.publishedAt <= :publishedBefore)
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
        @Param("filterByJobTypes") boolean filterByJobTypes,
        @Param("jobTypes") Set<JobType> jobTypes,
        @Param("workMode") WorkMode workMode,
        @Param("status") JobStatus status,
        @Param("salaryMin") BigDecimal salaryMin,
        @Param("salaryMax") BigDecimal salaryMax,
        @Param("salaryCurrency") String salaryCurrency,
        @Param("publishedAfter") LocalDateTime publishedAfter,
        @Param("publishedBefore") LocalDateTime publishedBefore,
        @Param("skill") String skill,
        Pageable pageable
    );
}
