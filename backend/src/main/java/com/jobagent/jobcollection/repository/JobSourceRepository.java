package com.jobagent.jobcollection.repository;
import com.jobagent.jobcollection.entity.JobSource;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
public interface JobSourceRepository extends JpaRepository<JobSource, Long> {
    boolean existsBySourceUrl(String sourceUrl);
    List<JobSource> findAllByActiveTrue();
}
