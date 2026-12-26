package com.jobagent.jobcollection.service;

import com.jobagent.common.exception.ResourceNotFoundException;
import com.jobagent.jobcollection.entity.JobFetchHistory;
import com.jobagent.jobcollection.entity.JobSource;
import com.jobagent.jobcollection.entity.JobSourceType;
import com.jobagent.jobcollection.repository.JobFetchHistoryRepository;
import com.jobagent.jobcollection.repository.JobSourceRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.client.ResourceAccessException;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class JobCollectionServiceTest {

    @Mock private JobSourceRepository sourceRepository;
    @Mock private JobFetchHistoryRepository historyRepository;
    @Mock private RssFeedReader feedReader;
    @Mock private RemoteOkApiReader remoteOkApiReader;
    @Mock private JobItemProcessingService itemProcessingService;

    @Test
    void retriesTemporaryNetworkFailuresAndCompletesFetch() {
        JobSource source = JobSource.builder()
            .id(12L)
            .name("Example feed")
            .type(JobSourceType.RSS)
            .sourceUrl("https://example.com/jobs.xml")
            .active(true)
            .build();
        when(sourceRepository.findById(12L)).thenReturn(Optional.of(source));
        when(historyRepository.save(any(JobFetchHistory.class)))
            .thenAnswer(invocation -> invocation.getArgument(0));
        when(feedReader.read(source.getSourceUrl()))
            .thenThrow(new ResourceAccessException("Connection timed out"))
            .thenReturn(List.of());

        JobCollectionService service = service();
        ReflectionTestUtils.setField(service, "retryAttempts", 2);
        ReflectionTestUtils.setField(service, "retryDelayMs", 0L);

        var result = service.fetchSource(12L);

        assertEquals("SUCCESS", result.status());
        assertEquals(0, result.fetchedCount());
        verify(feedReader, times(2)).read(source.getSourceUrl());
    }

    @Test
    void recordsTerminalExternalFailureInFetchHistory() {
        JobSource source = JobSource.builder()
            .id(12L)
            .name("Example feed")
            .type(JobSourceType.RSS)
            .sourceUrl("https://example.com/jobs.xml")
            .active(true)
            .build();
        when(sourceRepository.findById(12L)).thenReturn(Optional.of(source));
        when(historyRepository.save(any(JobFetchHistory.class)))
            .thenAnswer(invocation -> invocation.getArgument(0));
        when(feedReader.read(source.getSourceUrl()))
            .thenThrow(new ResourceAccessException("Connection timed out"));

        JobCollectionService service = service();
        ReflectionTestUtils.setField(service, "retryAttempts", 1);

        var result = service.fetchSource(12L);

        assertEquals("FAILED", result.status());
        assertNotNull(result.message());
        verify(historyRepository, times(2)).save(any(JobFetchHistory.class));
    }

    @Test
    void reportsUnknownSourceAsNotFound() {
        when(sourceRepository.findById(404L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> service().fetchSource(404L));
        verifyNoInteractions(historyRepository, feedReader, itemProcessingService);
    }

    @Test
    void rotatesThroughLargeFeedsAcrossCollectionRuns() {
        JobSource source = JobSource.builder()
            .id(12L)
            .name("Example feed")
            .type(JobSourceType.RSS)
            .sourceUrl("https://example.com/jobs.xml")
            .active(true)
            .build();
        RssJobItem first = new RssJobItem(
            "First job", "First description", "https://example.com/1",
            "Example", null, List.of(), null
        );
        RssJobItem second = new RssJobItem(
            "Second job", "Second description", "https://example.com/2",
            "Example", null, List.of(), null
        );
        when(sourceRepository.findById(12L)).thenReturn(Optional.of(source));
        when(sourceRepository.save(source)).thenReturn(source);
        when(historyRepository.save(any(JobFetchHistory.class)))
            .thenAnswer(invocation -> invocation.getArgument(0));
        when(feedReader.read(source.getSourceUrl())).thenReturn(List.of(first, second));
        when(itemProcessingService.process(12L, first))
            .thenReturn(JobItemProcessingService.ProcessingResult.CREATED);
        when(itemProcessingService.process(12L, second))
            .thenReturn(JobItemProcessingService.ProcessingResult.DUPLICATE);

        JobCollectionService service = service();
        ReflectionTestUtils.setField(service, "maxItemsPerFetch", 1);
        ReflectionTestUtils.setField(service, "retryDelayMs", 0L);

        var firstRun = service.fetchSource(12L);
        var secondRun = service.fetchSource(12L);

        assertEquals("PARTIAL_SUCCESS", firstRun.status());
        assertEquals(1, source.getNextItemOffset());
        assertEquals("SUCCESS", secondRun.status());
        assertEquals(0, source.getNextItemOffset());
        verify(itemProcessingService).process(12L, first);
        verify(itemProcessingService).process(12L, second);
    }

    private JobCollectionService service() {
        return new JobCollectionService(
            sourceRepository,
            historyRepository,
            feedReader,
            remoteOkApiReader,
            itemProcessingService
        );
    }
}
