package com.jobagent.application.service;

import com.jobagent.application.dto.JobApplicationStatusRequest;
import com.jobagent.application.dto.SubmissionConfirmationRequest;
import com.jobagent.application.entity.*;
import com.jobagent.application.repository.*;
import com.jobagent.candidate.entity.CandidateProfile;
import com.jobagent.candidate.repository.CandidateProfileRepository;
import com.jobagent.company.entity.Company;
import com.jobagent.job.entity.Job;
import com.jobagent.job.repository.JobRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class JobApplicationServiceTest {

    @Mock private JobApplicationRepository applicationRepository;
    @Mock private JobApplicationStatusHistoryRepository historyRepository;
    @Mock private CandidateProfileRepository candidateRepository;
    @Mock private JobRepository jobRepository;
    @Mock private ApplicationDraftRepository draftRepository;

    @InjectMocks private JobApplicationService service;

    @Test
    void preventsDirectStatusChangeToSubmitted() {
        JobApplication application = application(JobApplicationStatus.APPROVED);
        when(applicationRepository.findByIdAndCandidateId(11L, 1L))
            .thenReturn(Optional.of(application));

        IllegalArgumentException exception = assertThrows(
            IllegalArgumentException.class,
            () -> service.changeStatus(
                1L, 11L,
                new JobApplicationStatusRequest(JobApplicationStatus.SUBMITTED, "send")
            )
        );

        assertTrue(exception.getMessage().contains("confirm-submission"));
        verify(applicationRepository, never()).save(any());
    }

    @Test
    void requiresAnAttachedDraftBeforeApproval() {
        JobApplication application = application(JobApplicationStatus.PENDING_APPROVAL);
        when(applicationRepository.findByIdAndCandidateId(11L, 1L))
            .thenReturn(Optional.of(application));

        assertThrows(
            IllegalArgumentException.class,
            () -> service.changeStatus(
                1L, 11L,
                new JobApplicationStatusRequest(JobApplicationStatus.APPROVED, "validated")
            )
        );
        verify(applicationRepository, never()).save(any());
    }

    @Test
    void requiresExplicitConfirmationAndApprovedStatusBeforeSubmission() {
        JobApplication application = application(JobApplicationStatus.APPROVED);
        application.setDraft(ApplicationDraft.builder()
            .id(7L)
            .candidate(application.getCandidate())
            .job(application.getJob())
            .sourceCvId(2L)
            .sourceCvFilename("cv.pdf")
            .language("fr")
            .tailoredResume("Tailored CV")
            .coverLetter("Cover letter")
            .build());
        when(applicationRepository.findByIdAndCandidateId(11L, 1L))
            .thenReturn(Optional.of(application));
        when(applicationRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        assertThrows(
            IllegalArgumentException.class,
            () -> service.confirmSubmission(
                1L, 11L, new SubmissionConfirmationRequest(false, null)
            )
        );

        var response = service.confirmSubmission(
            1L, 11L, new SubmissionConfirmationRequest(true, "Submitted manually")
        );

        assertEquals(JobApplicationStatus.SUBMITTED, response.status());
        assertNotNull(response.submittedAt());
        verify(historyRepository).save(any(JobApplicationStatusHistory.class));
    }

    private JobApplication application(JobApplicationStatus status) {
        CandidateProfile candidate = CandidateProfile.builder()
            .id(1L).firstName("Test").lastName("Candidate")
            .email("test@example.com").build();
        Job job = Job.builder()
            .id(5L).title("Backend Java Developer")
            .company(Company.builder().id(3L).name("Example").build())
            .build();
        return JobApplication.builder()
            .id(11L).candidate(candidate).job(job).status(status).build();
    }
}
