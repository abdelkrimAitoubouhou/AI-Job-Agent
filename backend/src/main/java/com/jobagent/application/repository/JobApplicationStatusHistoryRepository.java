package com.jobagent.application.repository;

import com.jobagent.application.entity.JobApplicationStatusHistory;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface JobApplicationStatusHistoryRepository
    extends JpaRepository<JobApplicationStatusHistory, Long> {

    List<JobApplicationStatusHistory> findAllByApplicationIdOrderByChangedAtDesc(Long applicationId);
}
