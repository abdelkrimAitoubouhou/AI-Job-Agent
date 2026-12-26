package com.jobagent.jobcollection.repository;
import com.jobagent.jobcollection.entity.JobFetchHistory;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
public interface JobFetchHistoryRepository extends JpaRepository<JobFetchHistory, Long> {
    List<JobFetchHistory> findTop50ByJobSourceIdOrderByStartedAtDesc(Long sourceId);
    Optional<JobFetchHistory> findFirstByJobSourceIdAndFinishedAtIsNotNullOrderByFinishedAtDesc(Long sourceId);
}
