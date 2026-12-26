package com.jobagent.jobcollection.service;

import com.jobagent.jobcollection.dto.JobFetchHistoryResponse;
import com.jobagent.jobcollection.dto.JobFetchResult;
import com.jobagent.jobcollection.entity.JobFetchHistory;
import com.jobagent.jobcollection.entity.JobSource;
import com.jobagent.jobcollection.repository.JobFetchHistoryRepository;
import com.jobagent.jobcollection.repository.JobSourceRepository;
import lombok.extern.slf4j.Slf4j;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class JobCollectionService {
    private final JobSourceRepository sourceRepository;
    private final JobFetchHistoryRepository historyRepository;
    private final RssFeedReader feedReader;
    private final RemoteOkApiReader remoteOkApiReader;
    private final JobItemProcessingService jobItemProcessingService;

    @Transactional
    public JobFetchResult fetchSource(Long sourceId) {
        JobSource source = sourceRepository.findById(sourceId)
                .orElseThrow(() -> new com.jobagent.common.exception.ResourceNotFoundException("Job source not found: " + sourceId));
        if (!source.isActive()) throw new IllegalArgumentException("This job source is inactive.");

        JobFetchHistory history = historyRepository.save(
                JobFetchHistory.builder()
                        .jobSource(source)
                        .startedAt(LocalDateTime.now())
                        .status("RUNNING")
                        .fetchedCount(0)
                        .createdCount(0)
                        .updatedCount(0)
                        .duplicateCount(0)
                        .failedCount(0)
                        .build()
        );

        int fetched = 0, created = 0, updated = 0, duplicates = 0, failed = 0;
        String error = null;
        try {
            List<RssJobItem> items = switch (source.getType()) {
                case RSS -> feedReader.read(source.getSourceUrl());
                case REST_API -> {
                    if (source.getName().equalsIgnoreCase("RemoteOK")
                            || source.getSourceUrl().startsWith("https://remoteok.com/api")) {
                        yield remoteOkApiReader.read();
                    }
                    throw new IllegalArgumentException("No REST API adapter is configured for source: " + source.getName());
                }
            };
            fetched = items.size();

            for (RssJobItem item : items) {
                try {
                    JobItemProcessingService.ProcessingResult result =
                            jobItemProcessingService.process(sourceId, item);

                    if (result == JobItemProcessingService.ProcessingResult.CREATED) {
                        created++;
                    } else if (result == JobItemProcessingService.ProcessingResult.UPDATED) {
                        updated++;
                    } else if (result == JobItemProcessingService.ProcessingResult.DUPLICATE) {
                        duplicates++;
                    }
                } catch (Exception ex) {
                    failed++;
                    log.error(
                            "Error while processing job URL: {}",
                            item.link(),
                            ex
                    );
                }
            }
            if (failed == 0) {
                history.setStatus("SUCCESS");
            } else if (created + updated + duplicates > 0) {
                history.setStatus("PARTIAL_SUCCESS");
                error = "One or more listings could not be processed.";
                history.setErrorMessage(error);
            } else {
                history.setStatus("FAILED");
            }
        } catch (Exception ex) {
            error = ex.getMessage() == null ? "Job collection failed" : ex.getMessage();
            history.setStatus("FAILED");
            history.setErrorMessage(error.length() > 2000 ? error.substring(0, 2000) : error);
        }

        history.setFetchedCount(fetched);
        history.setCreatedCount(created);
        history.setUpdatedCount(updated);
        history.setDuplicateCount(duplicates);
        history.setFailedCount(failed);
        history.setFinishedAt(LocalDateTime.now());
        historyRepository.save(history);

        return new JobFetchResult(
                source.getId(),
                source.getName(),
                history.getStatus(),
                fetched,
                created,
                updated,
                duplicates,
                failed,
                history.getStartedAt(),
                history.getFinishedAt(),
                error
        );
    }

    @Transactional(readOnly = true)
    public List<JobFetchHistoryResponse> history(Long sourceId) {
        if (!sourceRepository.existsById(sourceId))
            throw new com.jobagent.common.exception.ResourceNotFoundException("Job source not found: " + sourceId);
        return historyRepository.findTop50ByJobSourceIdOrderByStartedAtDesc(sourceId)
                .stream().map(JobFetchHistoryResponse::from).toList();
    }

}
