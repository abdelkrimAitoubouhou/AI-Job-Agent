package com.jobagent.jobcollection.service;

import com.jobagent.jobcollection.dto.JobFetchHistoryResponse;
import com.jobagent.jobcollection.dto.JobFetchResult;
import com.jobagent.jobcollection.entity.JobFetchHistory;
import com.jobagent.jobcollection.entity.JobSource;
import com.jobagent.jobcollection.repository.JobFetchHistoryRepository;
import com.jobagent.jobcollection.repository.JobSourceRepository;
import org.springframework.beans.factory.annotation.Value;
import lombok.extern.slf4j.Slf4j;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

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
    @Value("${app.job-collection.retry-attempts:3}")
    private int retryAttempts;
    @Value("${app.job-collection.retry-delay-ms:500}")
    private long retryDelayMs;
    @Value("${app.job-collection.max-items-per-fetch:500}")
    private int maxItemsPerFetch;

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
            List<RssJobItem> items = readSourceWithRetry(source);
            fetched = items.size();

            int processingLimit = Math.max(1, maxItemsPerFetch);
            int offset = Math.max(0, source.getNextItemOffset());
            if (offset >= items.size()) offset = 0;
            int selectedCount = Math.min(processingLimit, Math.max(0, items.size() - offset));
            int skipped = Math.max(0, items.size() - selectedCount);
            for (RssJobItem item : items.stream().skip(offset).limit(processingLimit).toList()) {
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
            source.setNextItemOffset(skipped > 0 ? offset + selectedCount : 0);
            sourceRepository.save(source);
            if (failed == 0 && skipped == 0) {
                history.setStatus("SUCCESS");
            } else if (created + updated + duplicates > 0 || (failed == 0 && skipped > 0)) {
                history.setStatus("PARTIAL_SUCCESS");
                error = skipped > 0
                    ? "Fetch limit reached; " + skipped + " listings remain for the next collection."
                    : "One or more listings could not be processed.";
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

    private List<RssJobItem> readSourceWithRetry(JobSource source) {
        int attempts = Math.max(1, retryAttempts);
        for (int attempt = 1; ; attempt++) {
            try {
                return switch (source.getType()) {
                    case RSS -> feedReader.read(source.getSourceUrl());
                    case REST_API -> {
                        if (source.getName().equalsIgnoreCase("RemoteOK")
                            || source.getSourceUrl().startsWith("https://remoteok.com/api")) {
                            yield remoteOkApiReader.read();
                        }
                        throw new IllegalArgumentException(
                            "No REST API adapter is configured for source: " + source.getName()
                        );
                    }
                };
            } catch (RestClientException ex) {
                if (attempt >= attempts || !isRetryable(ex)) throw ex;
                long delay = Math.min(retryDelayMs * attempt, 30_000);
                log.warn(
                    "Temporary error collecting source {} (attempt {}/{}); retrying in {} ms",
                    source.getId(), attempt, attempts, delay
                );
                try {
                    Thread.sleep(delay);
                } catch (InterruptedException interrupted) {
                    Thread.currentThread().interrupt();
                    throw new IllegalStateException("Job collection retry was interrupted.", interrupted);
                }
            }
        }
    }

    private boolean isRetryable(RestClientException exception) {
        if (exception instanceof ResourceAccessException) return true;
        if (exception instanceof RestClientResponseException responseException) {
            int status = responseException.getStatusCode().value();
            return status == 429 || status >= 500;
        }
        return false;
    }

    @Transactional(readOnly = true)
    public List<JobFetchHistoryResponse> history(Long sourceId) {
        if (!sourceRepository.existsById(sourceId))
            throw new com.jobagent.common.exception.ResourceNotFoundException("Job source not found: " + sourceId);
        return historyRepository.findTop50ByJobSourceIdOrderByStartedAtDesc(sourceId)
                .stream().map(JobFetchHistoryResponse::from).toList();
    }

}
