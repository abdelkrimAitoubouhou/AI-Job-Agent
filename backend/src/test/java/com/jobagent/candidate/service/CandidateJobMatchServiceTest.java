package com.jobagent.candidate.service;

import com.jobagent.candidate.entity.CandidatePreference;
import com.jobagent.candidate.entity.CandidateProfile;
import com.jobagent.candidate.entity.CandidateSkill;
import com.jobagent.candidate.entity.enums.ContractType;
import com.jobagent.candidate.entity.enums.ProficiencyLevel;
import com.jobagent.candidate.repository.CandidatePreferenceRepository;
import com.jobagent.candidate.repository.CandidateProfileRepository;
import com.jobagent.candidate.repository.CandidateSkillRepository;
import com.jobagent.common.exception.ResourceNotFoundException;
import com.jobagent.company.entity.Company;
import com.jobagent.job.entity.Job;
import com.jobagent.job.entity.enums.JobStatus;
import com.jobagent.job.entity.enums.JobType;
import com.jobagent.job.entity.enums.WorkMode;
import com.jobagent.job.repository.JobRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CandidateJobMatchServiceTest {

    @Mock private CandidateProfileRepository profileRepository;
    @Mock private CandidatePreferenceRepository preferenceRepository;
    @Mock private CandidateSkillRepository skillRepository;
    @Mock private JobRepository jobRepository;

    @Test
    void scoresAndExplainsSkillTitleLocationContractRemoteAndSalaryFit() {
        CandidateProfile candidate = CandidateProfile.builder()
            .id(3L).firstName("Candidate").lastName("Example")
            .location("Rabat").build();
        CandidatePreference preference = CandidatePreference.builder()
            .candidate(candidate)
            .jobTitles(List.of("Java Developer"))
            .preferredCities(List.of("Casablanca"))
            .contractTypes(List.of(ContractType.CDI))
            .remotePreference(true)
            .minimumMatchScore(70)
            .minimumSalary(new BigDecimal("9000"))
            .salaryCurrency("MAD")
            .build();
        CandidateSkill skill = CandidateSkill.builder()
            .name("Java")
            .proficiencyLevel(ProficiencyLevel.ADVANCED)
            .yearsOfExperience(5)
            .build();
        Job job = job(5L, "Java Developer", "Requires 3 years of experience",
            Set.of("Java", "Spring"));

        when(profileRepository.findById(3L)).thenReturn(Optional.of(candidate));
        when(preferenceRepository.findByCandidateId(3L)).thenReturn(Optional.of(preference));
        when(skillRepository.findAllByCandidateId(3L)).thenReturn(List.of(skill));
        when(jobRepository.findAllByStatus(JobStatus.ACTIVE)).thenReturn(List.of(job));

        var result = service().findMatches(3L, 0, 10, false);

        assertEquals(1, result.getTotalElements());
        var match = result.getContent().getFirst();
        assertEquals(80, match.score());
        assertTrue(match.meetsMinimumScore());
        assertEquals(List.of("Java"), match.matchedSkills());
        assertEquals(List.of("Spring"), match.missingSkills());
        assertEquals(7, match.criteria().size());
        assertTrue(match.criteria().stream().anyMatch(c ->
            c.key().equals("skills") && c.status().equals("PARTIAL") && c.points() == 20
        ));
        assertTrue(match.criteria().stream().anyMatch(c -> c.key().equals("salary") && c.status().equals("MATCH")));
        assertTrue(match.criteria().stream().anyMatch(c -> c.key().equals("experience") && c.status().equals("MATCH")));
        assertTrue(match.gaps().stream().anyMatch(g -> g.contains("Spring")));
        assertTrue(match.strengths().stream().anyMatch(s -> s.contains("5 an(s) d'expérience")));
    }

    @Test
    void excludesBelowThresholdUnlessRequested() {
        CandidateProfile candidate = CandidateProfile.builder()
            .id(3L).firstName("Candidate").lastName("Example").build();
        CandidatePreference preference = CandidatePreference.builder()
            .candidate(candidate).jobTitles(List.of("Designer"))
            .preferredCities(List.of("Rabat")).contractTypes(List.of(ContractType.FREELANCE))
            .remotePreference(false).minimumMatchScore(70).build();

        when(profileRepository.findById(3L)).thenReturn(Optional.of(candidate));
        when(preferenceRepository.findByCandidateId(3L)).thenReturn(Optional.of(preference));
        when(skillRepository.findAllByCandidateId(3L)).thenReturn(List.of());
        when(jobRepository.findAllByStatus(JobStatus.ACTIVE)).thenReturn(
            List.of(
                job(5L, "Java Developer", "Build backend services", Set.of("Java")),
                job(6L, "Backend Engineer", "Build services", Set.of("Spring"))
            )
        );

        assertTrue(service().findMatches(3L, 0, 10, false).isEmpty());
        var firstPage = service().findMatches(3L, 0, 1, true);
        var secondPage = service().findMatches(3L, 1, 1, true);
        assertEquals(2, firstPage.getTotalElements());
        assertEquals(1, firstPage.getNumberOfElements());
        assertEquals(5L, firstPage.getContent().getFirst().job().id());
        assertEquals(6L, secondPage.getContent().getFirst().job().id());
        assertTrue(firstPage.getContent().getFirst().criteria().stream().anyMatch(c ->
            c.key().equals("experience") && c.status().equals("UNKNOWN")
        ));
    }

    @Test
    void rejectsMissingCandidateAndInvalidPagination() {
        when(profileRepository.findById(99L)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> service().findMatches(99L, 0, 10, false));
        assertThrows(IllegalArgumentException.class, () -> service().findMatches(3L, -1, 10, false));
        verifyNoInteractions(preferenceRepository, skillRepository, jobRepository);
    }

    private CandidateJobMatchService service() {
        return new CandidateJobMatchService(
            profileRepository, preferenceRepository, skillRepository, jobRepository
        );
    }

    private Job job(Long id, String title, String description, Set<String> skills) {
        return Job.builder()
            .id(id)
            .title(title)
            .description(description)
            .company(Company.builder().id(7L).name("Example").build())
            .location("Casablanca")
            .jobType(JobType.CDI)
            .workMode(WorkMode.REMOTE)
            .status(JobStatus.ACTIVE)
            .salaryMin(new BigDecimal("10000"))
            .salaryMax(new BigDecimal("12000"))
            .salaryCurrency("MAD")
            .requiredSkills(skills)
            .build();
    }
}
