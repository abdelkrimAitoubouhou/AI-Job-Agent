package com.jobagent.job.service;

import com.jobagent.company.repository.CompanyRepository;
import com.jobagent.job.entity.enums.JobStatus;
import com.jobagent.job.entity.enums.JobType;
import com.jobagent.job.entity.enums.WorkMode;
import com.jobagent.job.repository.JobRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class JobSearchServiceTest {

    @Mock
    private JobRepository jobRepository;

    @Mock
    private CompanyRepository companyRepository;

    @Test
    void forwardsAdvancedFiltersToRepository() {
        JobService service = new JobService(jobRepository, companyRepository);
        LocalDate after = LocalDate.of(2026, 1, 1);
        LocalDate before = LocalDate.of(2026, 1, 31);
        when(companyRepository.existsById(7L)).thenReturn(true);
        when(jobRepository.search(
            any(), any(), any(), any(), anyBoolean(), any(), any(), any(), any(), any(), any(), any(), any(), any(), any()
        )).thenReturn(new PageImpl<>(java.util.List.of()));

        service.search(
            " java ", 7L, " Rabat ", null, Set.of(JobType.CDI, JobType.FREELANCE),
            WorkMode.REMOTE, JobStatus.ACTIVE, new BigDecimal("5000"), new BigDecimal("10000"),
            "mad", after, before, " Spring ", 0, 10, "publishedAt", "desc"
        );

        verify(jobRepository).search(
            eq("java"), eq(7L), eq("Rabat"), isNull(), eq(true),
            eq(Set.of(JobType.CDI, JobType.FREELANCE)), eq(WorkMode.REMOTE), eq(JobStatus.ACTIVE),
            eq(new BigDecimal("5000")), eq(new BigDecimal("10000")), eq("MAD"),
            eq(after.atStartOfDay()), eq(before.atTime(23, 59, 59, 999_999_000)),
            eq("Spring"), any(PageRequest.class)
        );
    }

    @Test
    void rejectsSalaryBoundsWithoutCurrencyBeforeQuerying() {
        JobService service = new JobService(jobRepository, companyRepository);

        assertThrows(IllegalArgumentException.class, () -> service.search(
            null, null, null, null, null, null, null,
            new BigDecimal("5000"), null, null, null, null, null,
            0, 10, "publishedAt", "desc"
        ));

        verifyNoInteractions(jobRepository, companyRepository);
    }

    @Test
    void rejectsInvertedPublicationDates() {
        JobService service = new JobService(jobRepository, companyRepository);

        assertThrows(IllegalArgumentException.class, () -> service.search(
            null, null, null, null, null, null, null,
            null, null, null, LocalDate.of(2026, 2, 1), LocalDate.of(2026, 1, 1),
            null, 0, 10, "publishedAt", "desc"
        ));

        verifyNoInteractions(jobRepository, companyRepository);
    }
}
