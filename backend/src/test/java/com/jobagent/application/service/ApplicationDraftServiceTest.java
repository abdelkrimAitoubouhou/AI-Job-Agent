package com.jobagent.application.service;

import com.jobagent.application.dto.ApplicationDraftGenerationRequest;
import com.jobagent.application.entity.ApplicationDraft;
import com.jobagent.application.repository.ApplicationDraftRepository;
import com.jobagent.candidate.entity.CandidateDocument;
import com.jobagent.candidate.entity.CandidateProfile;
import com.jobagent.candidate.entity.enums.DocumentType;
import com.jobagent.candidate.repository.CandidateDocumentRepository;
import com.jobagent.candidate.repository.CandidateProfileRepository;
import com.jobagent.candidate.repository.CandidateSkillRepository;
import com.jobagent.candidate.service.CvParserService;
import com.jobagent.company.entity.Company;
import com.jobagent.job.entity.Job;
import com.jobagent.job.repository.JobRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ApplicationDraftServiceTest {

    @Mock private ApplicationDraftRepository draftRepository;
    @Mock private CandidateProfileRepository candidateRepository;
    @Mock private CandidateDocumentRepository documentRepository;
    @Mock private CandidateSkillRepository skillRepository;
    @Mock private JobRepository jobRepository;
    @Mock private CvParserService cvParserService;
    @Mock private ApplicationContentGenerator contentGenerator;

    @InjectMocks private ApplicationDraftService service;

    @Test
    void createsEditableDraftUsingLatestCvAndRequestedJob() {
        CandidateProfile candidate = candidate();
        Job job = job();
        CandidateDocument cv = cv();
        when(candidateRepository.findById(1L)).thenReturn(Optional.of(candidate));
        when(jobRepository.findWithCompanyAndSkillsById(5L)).thenReturn(Optional.of(job));
        when(draftRepository.existsByCandidateIdAndJobId(1L, 5L)).thenReturn(false);
        when(documentRepository
            .findAllByCandidateIdAndDocumentTypeAndActiveTrueOrderByUploadedAtDesc(1L, DocumentType.CV))
            .thenReturn(List.of(cv));
        when(cvParserService.extractText(1L, 3L)).thenReturn("CV source facts");
        when(skillRepository.findAllByCandidateId(1L)).thenReturn(List.of());
        when(contentGenerator.generate(any())).thenReturn(
            new ApplicationContentGenerator.Content("Tailored CV", "Cover letter")
        );
        when(draftRepository.save(any(ApplicationDraft.class)))
            .thenAnswer(invocation -> invocation.getArgument(0));

        var response = service.create(1L, new ApplicationDraftGenerationRequest(5L, null));

        assertEquals(1L, response.candidateId());
        assertEquals(5L, response.jobId());
        assertEquals(3L, response.sourceCvId());
        assertEquals("fr", response.language());
        assertEquals("Tailored CV", response.tailoredResume());
        assertEquals("Cover letter", response.coverLetter());

        ArgumentCaptor<ApplicationContentGenerator.Input> inputCaptor =
            ArgumentCaptor.forClass(ApplicationContentGenerator.Input.class);
        verify(contentGenerator).generate(inputCaptor.capture());
        assertEquals("Amina Candidate", inputCaptor.getValue().candidateName());
        assertEquals("Backend Engineer", inputCaptor.getValue().jobTitle());
        assertEquals("CV source facts", inputCaptor.getValue().cvText());
        assertEquals(List.of("Java"), inputCaptor.getValue().requiredSkills());
    }

    @Test
    void requiresAnUploadedReadableCvBeforeCallingTheGenerator() {
        when(candidateRepository.findById(1L)).thenReturn(Optional.of(candidate()));
        when(jobRepository.findWithCompanyAndSkillsById(5L)).thenReturn(Optional.of(job()));
        when(draftRepository.existsByCandidateIdAndJobId(1L, 5L)).thenReturn(false);
        when(documentRepository
            .findAllByCandidateIdAndDocumentTypeAndActiveTrueOrderByUploadedAtDesc(1L, DocumentType.CV))
            .thenReturn(List.of());

        ResponseStatusException exception = assertThrows(
            ResponseStatusException.class,
            () -> service.create(1L, new ApplicationDraftGenerationRequest(5L, "fr"))
        );

        assertEquals(HttpStatus.UNPROCESSABLE_ENTITY, exception.getStatusCode());
        verifyNoInteractions(cvParserService, contentGenerator);
    }

    @Test
    void preventsCreatingDuplicateDraftsForSameCandidateAndJob() {
        when(candidateRepository.findById(1L)).thenReturn(Optional.of(candidate()));
        when(jobRepository.findWithCompanyAndSkillsById(5L)).thenReturn(Optional.of(job()));
        when(draftRepository.existsByCandidateIdAndJobId(1L, 5L)).thenReturn(true);

        ResponseStatusException exception = assertThrows(
            ResponseStatusException.class,
            () -> service.create(1L, new ApplicationDraftGenerationRequest(5L, "en"))
        );

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());
        verifyNoInteractions(documentRepository, cvParserService, contentGenerator);
    }

    private CandidateProfile candidate() {
        return CandidateProfile.builder()
            .id(1L).firstName("Amina").lastName("Candidate")
            .email("amina@example.com").location("Casablanca")
            .build();
    }

    private CandidateDocument cv() {
        return CandidateDocument.builder()
            .id(3L).candidate(candidate()).originalFilename("resume.pdf")
            .storageKey("cv-3.pdf").documentType(DocumentType.CV)
            .active(true).build();
    }

    private Job job() {
        return Job.builder()
            .id(5L).title("Backend Engineer").description("Build Java services.")
            .company(Company.builder().id(8L).name("Example Corp").build())
            .requiredSkills(Set.of("Java"))
            .build();
    }
}
