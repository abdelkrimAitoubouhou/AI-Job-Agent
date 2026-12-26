package com.jobagent.jobcollection.service;

import com.jobagent.company.entity.Company;
import com.jobagent.company.repository.CompanyRepository;
import com.jobagent.job.entity.Job;
import com.jobagent.job.entity.enums.JobType;
import com.jobagent.job.entity.enums.WorkMode;
import com.jobagent.job.repository.JobRepository;
import com.jobagent.jobcollection.entity.JobSource;
import com.jobagent.jobcollection.repository.JobSourceRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class JobItemProcessingServiceTest {

    @Mock
    private JobRepository jobRepository;

    @Mock
    private CompanyRepository companyRepository;

    @Mock
    private JobSourceRepository sourceRepository;

    @Test
    void normalizesAndPersistsCollectedJobDetails() {
        JobSource source = JobSource.builder()
            .id(4L)
            .name("RSS board")
            .location("Default location")
            .defaultJobType(JobType.CDI)
            .defaultWorkMode(WorkMode.HYBRID)
            .build();
        Company company = Company.builder().id(8L).name("Example Inc").build();
        when(sourceRepository.findById(4L)).thenReturn(Optional.of(source));
        when(jobRepository.findBySourceUrl("https://jobs.example.com/post/1"))
            .thenReturn(Optional.empty());
        when(companyRepository.findByNameIgnoreCase("Example Inc"))
            .thenReturn(Optional.of(company));

        RssJobItem item = new RssJobItem(
            "Senior Java Engineer", "Build Spring services", "https://jobs.example.com/post/1/?utm_source=rss",
            "Example Inc", null, List.of("Java", "Spring"), JobType.UNKNOWN,
            WorkMode.REMOTE, "Casablanca", new BigDecimal("8000"), new BigDecimal("12000"),
            "MAD", LocalDate.of(2027, 1, 31)
        );
        JobItemProcessingService service = new JobItemProcessingService(
            jobRepository, companyRepository, sourceRepository
        );

        JobItemProcessingService.ProcessingResult result = service.process(4L, item);

        ArgumentCaptor<Job> savedJob = ArgumentCaptor.forClass(Job.class);
        verify(jobRepository).save(savedJob.capture());
        assertEquals(JobItemProcessingService.ProcessingResult.CREATED, result);
        assertEquals("https://jobs.example.com/post/1", savedJob.getValue().getSourceUrl());
        assertEquals("Casablanca", savedJob.getValue().getLocation());
        assertEquals(JobType.CDI, savedJob.getValue().getJobType());
        assertEquals(WorkMode.REMOTE, savedJob.getValue().getWorkMode());
        assertEquals(new BigDecimal("8000"), savedJob.getValue().getSalaryMin());
        assertEquals(new BigDecimal("12000"), savedJob.getValue().getSalaryMax());
        assertEquals("MAD", savedJob.getValue().getSalaryCurrency());
        assertEquals(LocalDate.of(2027, 1, 31), savedJob.getValue().getExpiresAt());
    }
}
