package com.jobagent.jobcollection.config;

import com.jobagent.jobcollection.repository.JobSourceRepository;
import com.jobagent.jobcollection.repository.JobFetchHistoryRepository;
import com.jobagent.jobcollection.service.JobCollectionService;
import com.jobagent.job.service.JobService;
import lombok.extern.slf4j.Slf4j;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import java.time.LocalDateTime;

@Configuration
@EnableScheduling
@RequiredArgsConstructor
@Slf4j
public class JobCollectionSchedulingConfig {
    private final JobSourceRepository sourceRepository;
    private final JobFetchHistoryRepository historyRepository;
    private final JobCollectionService collectionService;
    private final JobService jobService;

    @Scheduled(fixedDelayString = "${app.job-collection.scheduler-check-delay-ms:60000}",
               initialDelayString = "${app.job-collection.initial-delay-ms:60000}")
    public void collectActiveSources() {
        LocalDateTime now = LocalDateTime.now();
        sourceRepository.findAllByActiveTrue().forEach(source -> {
            try {
                var lastFetch = historyRepository
                    .findFirstByJobSourceIdAndFinishedAtIsNotNullOrderByFinishedAtDesc(source.getId());
                if (lastFetch.isPresent()
                    && lastFetch.get().getFinishedAt()
                        .plusMinutes(source.getFetchIntervalMinutes()).isAfter(now)) {
                    return;
                }
                collectionService.fetchSource(source.getId());
            }
            catch (Exception ex) {
                log.error("Scheduled collection failed for source {}", source.getId(), ex);
            }
        });
    }

    // Expires active jobs once per day.
    @Scheduled(cron = "${app.job-collection.expire-cron:0 15 3 * * *}")
    public void expireJobs() {
        jobService.expireOldJobs();
    }
}
