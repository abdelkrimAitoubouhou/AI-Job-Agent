package com.jobagent.jobcollection.config;

import com.jobagent.jobcollection.dto.JobFetchResult;
import com.jobagent.jobcollection.entity.JobFetchHistory;
import com.jobagent.jobcollection.entity.JobSource;
import com.jobagent.jobcollection.repository.JobFetchHistoryRepository;
import com.jobagent.jobcollection.repository.JobSourceRepository;
import com.jobagent.jobcollection.service.JobCollectionService;
import com.jobagent.job.service.JobService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class JobCollectionSchedulingConfigTest {

    @Mock private JobSourceRepository sourceRepository;
    @Mock private JobFetchHistoryRepository historyRepository;
    @Mock private JobCollectionService collectionService;
    @Mock private JobService jobService;

    @Test
    void skipsSourcesBeforeTheirConfiguredInterval() {
        JobSource source = JobSource.builder()
            .id(5L)
            .name("Slow feed")
            .fetchIntervalMinutes(360)
            .build();
        when(sourceRepository.findAllByActiveTrue()).thenReturn(List.of(source));
        when(historyRepository.findFirstByJobSourceIdAndFinishedAtIsNotNullOrderByFinishedAtDesc(5L))
            .thenReturn(Optional.of(JobFetchHistory.builder()
                .startedAt(LocalDateTime.now().minusMinutes(20))
                .finishedAt(LocalDateTime.now().minusMinutes(20))
                .build()));

        config().collectActiveSources();

        verifyNoInteractions(collectionService);
    }

    @Test
    void runsSourcesWhenTheirConfiguredIntervalHasElapsed() {
        JobSource source = JobSource.builder()
            .id(5L)
            .name("Frequent feed")
            .fetchIntervalMinutes(15)
            .build();
        when(sourceRepository.findAllByActiveTrue()).thenReturn(List.of(source));
        when(historyRepository.findFirstByJobSourceIdAndFinishedAtIsNotNullOrderByFinishedAtDesc(5L))
            .thenReturn(Optional.of(JobFetchHistory.builder()
                .startedAt(LocalDateTime.now().minusMinutes(20))
                .finishedAt(LocalDateTime.now().minusMinutes(20))
                .build()));
        when(collectionService.fetchSource(5L)).thenReturn(
            new JobFetchResult(5L, "Frequent feed", "SUCCESS", 0, 0, 0, 0, 0,
                LocalDateTime.now().minusSeconds(1), LocalDateTime.now(), null)
        );

        config().collectActiveSources();

        verify(collectionService).fetchSource(5L);
    }

    private JobCollectionSchedulingConfig config() {
        return new JobCollectionSchedulingConfig(
            sourceRepository, historyRepository, collectionService, jobService
        );
    }
}
