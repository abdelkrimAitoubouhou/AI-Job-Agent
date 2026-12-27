package com.jobagent.application.service;

import com.jobagent.application.dto.*;
import com.jobagent.application.entity.*;
import com.jobagent.application.repository.*;
import com.jobagent.candidate.entity.CandidateProfile;
import com.jobagent.candidate.repository.CandidateProfileRepository;
import com.jobagent.common.exception.ResourceNotFoundException;
import com.jobagent.job.entity.Job;
import com.jobagent.job.repository.JobRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
@RequiredArgsConstructor
@Transactional
public class JobApplicationService {

    private final JobApplicationRepository applicationRepository;
    private final JobApplicationStatusHistoryRepository historyRepository;
    private final CandidateProfileRepository candidateRepository;
    private final JobRepository jobRepository;
    private final ApplicationDraftRepository draftRepository;

    public JobApplicationResponse create(Long candidateId, JobApplicationCreateRequest request) {
        CandidateProfile candidate = findCandidate(candidateId);
        Job job = jobRepository.findWithCompanyAndSkillsById(request.jobId())
            .orElseThrow(() -> new ResourceNotFoundException("Job not found: " + request.jobId()));

        if (applicationRepository.existsByCandidateIdAndJobId(candidateId, job.getId())) {
            throw new IllegalArgumentException(
                "This job is already present in your application tracker."
            );
        }

        JobApplication application = JobApplication.builder()
            .candidate(candidate)
            .job(job)
            .status(JobApplicationStatus.SAVED)
            .build();
        application = applicationRepository.save(application);
        addHistory(application, null, JobApplicationStatus.SAVED, "Job saved to the application tracker.");
        return JobApplicationResponse.from(application);
    }

    @Transactional(readOnly = true)
    public Page<JobApplicationResponse> findAll(
        Long candidateId, JobApplicationStatus status, int page, int size
    ) {
        findCandidate(candidateId);
        validatePage(page, size);
        PageRequest pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "updatedAt"));
        Page<JobApplication> result = status == null
            ? applicationRepository.findAllByCandidateId(candidateId, pageable)
            : applicationRepository.findAllByCandidateIdAndStatus(candidateId, status, pageable);
        return result.map(JobApplicationResponse::from);
    }

    @Transactional(readOnly = true)
    public JobApplicationDashboardResponse dashboard(Long candidateId) {
        findCandidate(candidateId);
        long toReview = count(candidateId, JobApplicationStatus.TO_REVIEW);
        long saved = count(candidateId, JobApplicationStatus.SAVED);
        long rejected = count(candidateId, JobApplicationStatus.REJECTED);
        long selected = count(candidateId, JobApplicationStatus.SELECTED);
        long preparing = count(candidateId, JobApplicationStatus.PREPARING);
        long pendingApproval = count(candidateId, JobApplicationStatus.PENDING_APPROVAL);
        long approved = count(candidateId, JobApplicationStatus.APPROVED);
        long submitted = count(candidateId, JobApplicationStatus.SUBMITTED);
        long interviews = count(candidateId, JobApplicationStatus.INTERVIEW);
        long refused = count(candidateId, JobApplicationStatus.REFUSED);
        long accepted = count(candidateId, JobApplicationStatus.ACCEPTED);
        long closed = count(candidateId, JobApplicationStatus.CLOSED);
        long total = toReview + saved + rejected + selected + preparing + pendingApproval
            + approved + submitted + interviews + refused + accepted + closed;
        long dueReminders = applicationRepository
            .countByCandidateIdAndReminderAtIsNotNullAndReminderAtLessThanEqual(
                candidateId, LocalDateTime.now()
            );
        return new JobApplicationDashboardResponse(
            total, toReview, saved, rejected, selected, preparing, pendingApproval,
            approved, submitted, interviews, refused, accepted, closed, dueReminders
        );
    }

    private long count(Long candidateId, JobApplicationStatus status) {
        return applicationRepository.countByCandidateIdAndStatus(candidateId, status);
    }

    @Transactional(readOnly = true)
    public JobApplicationResponse findById(Long candidateId, Long applicationId) {
        return JobApplicationResponse.from(findApplication(candidateId, applicationId));
    }

    @Transactional(readOnly = true)
    public List<JobApplicationHistoryResponse> findHistory(Long candidateId, Long applicationId) {
        findApplication(candidateId, applicationId);
        return historyRepository.findAllByApplicationIdOrderByChangedAtDesc(applicationId)
            .stream().map(JobApplicationHistoryResponse::from).toList();
    }

    public JobApplicationResponse update(
        Long candidateId, Long applicationId, JobApplicationUpdateRequest request
    ) {
        JobApplication application = findApplication(candidateId, applicationId);

        if (request.draftId() != null) {
            ApplicationDraft draft = draftRepository.findByIdAndCandidateId(
                    request.draftId(), candidateId
                )
                .orElseThrow(() -> new ResourceNotFoundException(
                    "Application draft not found: " + request.draftId()
                ));
            if (!draft.getJob().getId().equals(application.getJob().getId())) {
                throw new IllegalArgumentException(
                    "The application draft must belong to the same job."
                );
            }
            application.setDraft(draft);
        }

        application.setNotes(request.notes());
        application.setNextAction(request.nextAction());
        application.setReminderAt(request.reminderAt());
        return JobApplicationResponse.from(applicationRepository.save(application));
    }

    public JobApplicationResponse changeStatus(
        Long candidateId, Long applicationId, JobApplicationStatusRequest request
    ) {
        JobApplication application = findApplication(candidateId, applicationId);
        transition(application, request.status(), request.note());
        return JobApplicationResponse.from(applicationRepository.save(application));
    }

    public JobApplicationResponse confirmSubmission(
        Long candidateId, Long applicationId, SubmissionConfirmationRequest request
    ) {
        if (!Boolean.TRUE.equals(request.confirmed())) {
            throw new IllegalArgumentException(
                "Submission was not confirmed. The application status has not changed."
            );
        }

        JobApplication application = findApplication(candidateId, applicationId);
        if (application.getStatus() != JobApplicationStatus.APPROVED) {
            throw new IllegalArgumentException(
                "The application must be approved before confirming that it was submitted."
            );
        }
        if (application.getDraft() == null
            || isBlank(application.getDraft().getTailoredResume())
            || isBlank(application.getDraft().getCoverLetter())) {
            throw new IllegalArgumentException(
                "A complete application draft must be attached before submission."
            );
        }

        transition(
            application,
            JobApplicationStatus.SUBMITTED,
            request.note() == null || request.note().isBlank()
                ? "The user confirmed that the application was submitted."
                : request.note(),
            true
        );
        application.setSubmittedAt(LocalDateTime.now());
        application.setReminderAt(null);
        application.setNextAction(null);
        return JobApplicationResponse.from(applicationRepository.save(application));
    }

    @Transactional(readOnly = true)
    public Page<JobApplicationResponse> findDueReminders(
        Long candidateId, int page, int size
    ) {
        findCandidate(candidateId);
        validatePage(page, size);
        return applicationRepository
            .findAllByCandidateIdAndReminderAtIsNotNullAndReminderAtLessThanEqual(
                candidateId,
                LocalDateTime.now(),
                PageRequest.of(page, size, Sort.by(Sort.Direction.ASC, "reminderAt"))
            )
            .map(JobApplicationResponse::from);
    }

    private void transition(
        JobApplication application, JobApplicationStatus target, String note
    ) {
        transition(application, target, note, false);
    }

    private void transition(
        JobApplication application,
        JobApplicationStatus target,
        String note,
        boolean submissionConfirmed
    ) {
        if (target == JobApplicationStatus.SUBMITTED && !submissionConfirmed) {
            throw new IllegalArgumentException(
                "Use the explicit confirm-submission endpoint after validating the application."
            );
        }
        JobApplicationStatus current = application.getStatus();
        if (current == target) {
            throw new IllegalArgumentException("The application already has this status.");
        }
        if (!ALLOWED_TRANSITIONS.getOrDefault(current, Set.of()).contains(target)) {
            throw new IllegalArgumentException(
                "Invalid application status transition: " + current + " -> " + target
            );
        }
        if (target == JobApplicationStatus.PENDING_APPROVAL
            || target == JobApplicationStatus.APPROVED) {
            validateDraftForApproval(application);
        }
        application.setStatus(target);
        addHistory(application, current, target, note);
    }

    private void validateDraftForApproval(JobApplication application) {
        ApplicationDraft draft = application.getDraft();
        if (draft == null) {
            throw new IllegalArgumentException(
                "Attach an application draft before approving the application."
            );
        }
        if (isBlank(draft.getTailoredResume()) || isBlank(draft.getCoverLetter())) {
            throw new IllegalArgumentException(
                "The CV and cover letter must both be completed before approval."
            );
        }
    }

    private void addHistory(
        JobApplication application,
        JobApplicationStatus previous,
        JobApplicationStatus next,
        String note
    ) {
        historyRepository.save(JobApplicationStatusHistory.builder()
            .application(application)
            .previousStatus(previous)
            .newStatus(next)
            .note(note)
            .build());
    }

    private CandidateProfile findCandidate(Long candidateId) {
        return candidateRepository.findById(candidateId)
            .orElseThrow(() -> new ResourceNotFoundException(
                "Candidate not found: " + candidateId
            ));
    }

    private JobApplication findApplication(Long candidateId, Long applicationId) {
        return applicationRepository.findByIdAndCandidateId(applicationId, candidateId)
            .orElseThrow(() -> new ResourceNotFoundException(
                "Job application not found: " + applicationId
            ));
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    private void validatePage(int page, int size) {
        if (page < 0) throw new IllegalArgumentException("Page must be greater than or equal to 0.");
        if (size < 1 || size > 100) throw new IllegalArgumentException("Page size must be between 1 and 100.");
    }

    private static final Map<JobApplicationStatus, Set<JobApplicationStatus>> ALLOWED_TRANSITIONS =
        new EnumMap<>(JobApplicationStatus.class);

    static {
        ALLOWED_TRANSITIONS.put(JobApplicationStatus.TO_REVIEW, EnumSet.of(
            JobApplicationStatus.SAVED, JobApplicationStatus.REJECTED,
            JobApplicationStatus.SELECTED, JobApplicationStatus.PREPARING
        ));
        ALLOWED_TRANSITIONS.put(JobApplicationStatus.SAVED, EnumSet.of(
            JobApplicationStatus.TO_REVIEW, JobApplicationStatus.REJECTED,
            JobApplicationStatus.SELECTED, JobApplicationStatus.PREPARING
        ));
        ALLOWED_TRANSITIONS.put(JobApplicationStatus.REJECTED, EnumSet.of(
            JobApplicationStatus.SAVED, JobApplicationStatus.CLOSED
        ));
        ALLOWED_TRANSITIONS.put(JobApplicationStatus.SELECTED, EnumSet.of(
            JobApplicationStatus.SAVED, JobApplicationStatus.REJECTED,
            JobApplicationStatus.PREPARING
        ));
        ALLOWED_TRANSITIONS.put(JobApplicationStatus.PREPARING, EnumSet.of(
            JobApplicationStatus.SAVED, JobApplicationStatus.REJECTED,
            JobApplicationStatus.PENDING_APPROVAL
        ));
        ALLOWED_TRANSITIONS.put(JobApplicationStatus.PENDING_APPROVAL, EnumSet.of(
            JobApplicationStatus.PREPARING, JobApplicationStatus.APPROVED
        ));
        ALLOWED_TRANSITIONS.put(JobApplicationStatus.APPROVED, EnumSet.of(
            JobApplicationStatus.PREPARING, JobApplicationStatus.SUBMITTED
        ));
        ALLOWED_TRANSITIONS.put(JobApplicationStatus.SUBMITTED, EnumSet.of(
            JobApplicationStatus.INTERVIEW, JobApplicationStatus.REFUSED,
            JobApplicationStatus.ACCEPTED, JobApplicationStatus.CLOSED
        ));
        ALLOWED_TRANSITIONS.put(JobApplicationStatus.INTERVIEW, EnumSet.of(
            JobApplicationStatus.REFUSED, JobApplicationStatus.ACCEPTED,
            JobApplicationStatus.CLOSED
        ));
        ALLOWED_TRANSITIONS.put(JobApplicationStatus.REFUSED, EnumSet.of(
            JobApplicationStatus.CLOSED
        ));
        ALLOWED_TRANSITIONS.put(JobApplicationStatus.ACCEPTED, EnumSet.of(JobApplicationStatus.CLOSED));
    }
}
