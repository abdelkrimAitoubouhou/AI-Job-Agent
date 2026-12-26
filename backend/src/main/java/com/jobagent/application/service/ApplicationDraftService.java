package com.jobagent.application.service;

import com.jobagent.application.dto.ApplicationDraftGenerationRequest;
import com.jobagent.application.dto.ApplicationDraftResponse;
import com.jobagent.application.dto.ApplicationDraftUpdateRequest;
import com.jobagent.application.entity.ApplicationDraft;
import com.jobagent.application.repository.ApplicationDraftRepository;
import com.jobagent.candidate.entity.CandidateDocument;
import com.jobagent.candidate.entity.CandidateProfile;
import com.jobagent.candidate.entity.CandidateSkill;
import com.jobagent.candidate.entity.enums.DocumentType;
import com.jobagent.candidate.repository.CandidateDocumentRepository;
import com.jobagent.candidate.repository.CandidateProfileRepository;
import com.jobagent.candidate.repository.CandidateSkillRepository;
import com.jobagent.candidate.service.CvParserService;
import com.jobagent.common.exception.ResourceNotFoundException;
import com.jobagent.job.entity.Job;
import com.jobagent.job.repository.JobRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Locale;

@Service
@RequiredArgsConstructor
public class ApplicationDraftService {

    private static final int MAX_CV_TEXT_LENGTH = 30000;
    private static final int MAX_JOB_DESCRIPTION_LENGTH = 20000;

    private final ApplicationDraftRepository draftRepository;
    private final CandidateProfileRepository candidateRepository;
    private final CandidateDocumentRepository documentRepository;
    private final CandidateSkillRepository skillRepository;
    private final JobRepository jobRepository;
    private final CvParserService cvParserService;
    private final ApplicationContentGenerator contentGenerator;

    public ApplicationDraftResponse create(
        Long candidateId, ApplicationDraftGenerationRequest request
    ) {
        CandidateProfile candidate = findCandidate(candidateId);
        Job job = findJob(request.jobId());
        if (draftRepository.existsByCandidateIdAndJobId(candidateId, job.getId())) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "An application draft already exists for this job; use the regenerate endpoint."
            );
        }

        CandidateDocument sourceCv = findLatestCv(candidateId);
        String language = normalizeLanguage(request.language());
        ApplicationContentGenerator.Content content = generate(candidate, job, sourceCv, language);

        ApplicationDraft draft = ApplicationDraft.builder()
            .candidate(candidate)
            .job(job)
            .sourceCvId(sourceCv.getId())
            .sourceCvFilename(sourceCv.getOriginalFilename())
            .language(language)
            .tailoredResume(content.tailoredResume())
            .coverLetter(content.coverLetter())
            .build();
        return ApplicationDraftResponse.from(draftRepository.save(draft));
    }

    public Page<ApplicationDraftResponse> findAll(Long candidateId, int page, int size) {
        findCandidate(candidateId);
        validatePage(page, size);
        return draftRepository.findAllByCandidateIdOrderByUpdatedAtDesc(
                candidateId, PageRequest.of(page, size)
            )
            .map(ApplicationDraftResponse::from);
    }

    public ApplicationDraftResponse findById(Long candidateId, Long draftId) {
        return ApplicationDraftResponse.from(findDraft(candidateId, draftId));
    }

    public ApplicationDraftResponse update(
        Long candidateId, Long draftId, ApplicationDraftUpdateRequest request
    ) {
        ApplicationDraft draft = findDraft(candidateId, draftId);
        draft.setTailoredResume(request.tailoredResume().trim());
        draft.setCoverLetter(request.coverLetter().trim());
        return ApplicationDraftResponse.from(draftRepository.save(draft));
    }

    public ApplicationDraftResponse regenerate(
        Long candidateId, Long draftId, String requestedLanguage
    ) {
        ApplicationDraft draft = findDraft(candidateId, draftId);
        Job job = findJob(draft.getJob().getId());
        CandidateDocument sourceCv = findLatestCv(candidateId);
        String language = normalizeLanguage(requestedLanguage);
        ApplicationContentGenerator.Content content = generate(
            draft.getCandidate(), job, sourceCv, language
        );

        draft.setJob(job);
        draft.setSourceCvId(sourceCv.getId());
        draft.setSourceCvFilename(sourceCv.getOriginalFilename());
        draft.setLanguage(language);
        draft.setTailoredResume(content.tailoredResume());
        draft.setCoverLetter(content.coverLetter());
        return ApplicationDraftResponse.from(draftRepository.save(draft));
    }

    private ApplicationContentGenerator.Content generate(
        CandidateProfile candidate, Job job, CandidateDocument sourceCv, String language
    ) {
        String cvText = cvParserService.extractText(candidate.getId(), sourceCv.getId());
        if (cvText.length() > MAX_CV_TEXT_LENGTH) {
            throw new ResponseStatusException(
                HttpStatus.UNPROCESSABLE_ENTITY,
                "The CV contains too much text for safe generation; upload a shorter version."
            );
        }
        String jobDescription = job.getDescription() == null ? "" : job.getDescription();
        if (jobDescription.length() > MAX_JOB_DESCRIPTION_LENGTH) {
            throw new ResponseStatusException(
                HttpStatus.UNPROCESSABLE_ENTITY,
                "The job description is too long to generate an application draft."
            );
        }

        List<String> candidateSkills = skillRepository.findAllByCandidateId(candidate.getId())
            .stream()
            .map(this::formatSkill)
            .toList();
        List<String> requiredSkills = job.getRequiredSkills() == null
            ? List.of()
            : job.getRequiredSkills().stream().sorted().toList();

        return contentGenerator.generate(new ApplicationContentGenerator.Input(
            candidate.getFirstName() + " " + candidate.getLastName(),
            candidate.getLocation(),
            candidateSkills,
            cvText,
            job.getTitle(),
            job.getCompany().getName(),
            job.getLocation(),
            jobDescription,
            requiredSkills,
            language
        ));
    }

    private String formatSkill(CandidateSkill skill) {
        String experience = skill.getYearsOfExperience() == null
            ? ""
            : ", " + skill.getYearsOfExperience() + " years";
        return skill.getName() + " (" + skill.getProficiencyLevel() + experience + ")";
    }

    private CandidateProfile findCandidate(Long candidateId) {
        return candidateRepository.findById(candidateId)
            .orElseThrow(() -> new ResourceNotFoundException(
                "Candidate not found: " + candidateId
            ));
    }

    private Job findJob(Long jobId) {
        return jobRepository.findWithCompanyAndSkillsById(jobId)
            .orElseThrow(() -> new ResourceNotFoundException("Job not found: " + jobId));
    }

    private CandidateDocument findLatestCv(Long candidateId) {
        return documentRepository.findAllByCandidateIdAndDocumentTypeAndActiveTrueOrderByUploadedAtDesc(
                candidateId, DocumentType.CV
            )
            .stream()
            .findFirst()
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.UNPROCESSABLE_ENTITY,
                "Upload a readable CV before generating an application draft."
            ));
    }

    private ApplicationDraft findDraft(Long candidateId, Long draftId) {
        return draftRepository.findByIdAndCandidateId(draftId, candidateId)
            .orElseThrow(() -> new ResourceNotFoundException(
                "Application draft not found: " + draftId
            ));
    }

    private String normalizeLanguage(String requestedLanguage) {
        String language = requestedLanguage == null || requestedLanguage.isBlank()
            ? "fr"
            : requestedLanguage.trim().toLowerCase(Locale.ROOT);
        if (!List.of("fr", "en").contains(language)) {
            throw new IllegalArgumentException("Language must be fr or en.");
        }
        return language;
    }

    private void validatePage(int page, int size) {
        if (page < 0) {
            throw new IllegalArgumentException("Page must be greater than or equal to 0.");
        }
        if (size < 1 || size > 100) {
            throw new IllegalArgumentException("Page size must be between 1 and 100.");
        }
    }
}
