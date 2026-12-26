package com.jobagent.candidate.service;

import com.jobagent.candidate.dto.CandidateJobMatchResponse;
import com.jobagent.candidate.dto.CandidateMatchCriterion;
import com.jobagent.candidate.entity.CandidatePreference;
import com.jobagent.candidate.entity.CandidateProfile;
import com.jobagent.candidate.entity.CandidateSkill;
import com.jobagent.candidate.entity.enums.ContractType;
import com.jobagent.candidate.repository.CandidatePreferenceRepository;
import com.jobagent.candidate.repository.CandidateProfileRepository;
import com.jobagent.candidate.repository.CandidateSkillRepository;
import com.jobagent.common.exception.ResourceNotFoundException;
import com.jobagent.job.dto.JobResponse;
import com.jobagent.job.entity.Job;
import com.jobagent.job.entity.enums.JobStatus;
import com.jobagent.job.entity.enums.JobType;
import com.jobagent.job.entity.enums.WorkMode;
import com.jobagent.job.repository.JobRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
@RequiredArgsConstructor
public class CandidateJobMatchService {

    private static final double SKILL_WEIGHT = 40;
    private static final double EXPERIENCE_WEIGHT = 10;
    private static final double TITLE_WEIGHT = 20;
    private static final double LOCATION_WEIGHT = 10;
    private static final double CONTRACT_WEIGHT = 10;
    private static final double REMOTE_WEIGHT = 5;
    private static final double SALARY_WEIGHT = 5;

    private final CandidateProfileRepository profileRepository;
    private final CandidatePreferenceRepository preferenceRepository;
    private final CandidateSkillRepository skillRepository;
    private final JobRepository jobRepository;

    @Transactional(readOnly = true)
    public Page<CandidateJobMatchResponse> findMatches(
        Long candidateId, int page, int size, boolean includeBelowThreshold
    ) {
        validatePage(page, size);
        CandidateProfile candidate = profileRepository.findById(candidateId)
            .orElseThrow(() -> new ResourceNotFoundException("Candidate not found: " + candidateId));
        CandidatePreference preference = preferenceRepository.findByCandidateId(candidateId).orElse(null);
        List<CandidateSkill> skills = skillRepository.findAllByCandidateId(candidateId);

        int minimumScore = preference == null || preference.getMinimumMatchScore() == null
            ? 70
            : preference.getMinimumMatchScore();

        List<CandidateJobMatchResponse> matches = jobRepository.findAllByStatus(JobStatus.ACTIVE).stream()
            .map(job -> score(candidate, preference, skills, job, minimumScore))
            .filter(match -> includeBelowThreshold || match.meetsMinimumScore())
            .sorted(Comparator.comparingInt(CandidateJobMatchResponse::score).reversed()
                .thenComparing(match -> match.job().publishedAt(),
                    Comparator.nullsLast(Comparator.reverseOrder()))
                .thenComparing(match -> match.job().id()))
            .toList();

        long offset = (long) page * size;
        int start = (int) Math.min(offset, matches.size());
        int end = Math.min(start + size, matches.size());
        return new PageImpl<>(matches.subList(start, end), PageRequest.of(page, size), matches.size());
    }

    private CandidateJobMatchResponse score(
        CandidateProfile candidate,
        CandidatePreference preference,
        List<CandidateSkill> candidateSkills,
        Job job,
        int minimumScore
    ) {
        Map<String, CandidateSkill> skillByName = new HashMap<>();
        candidateSkills.forEach(skill -> skillByName.put(normalizeSkill(skill.getName()), skill));
        Set<String> matchedSkills = new LinkedHashSet<>();
        Set<String> missingSkills = new LinkedHashSet<>();
        for (String requiredSkill : safeSet(job.getRequiredSkills())) {
            if (skillByName.containsKey(normalizeSkill(requiredSkill))) {
                matchedSkills.add(requiredSkill);
            } else {
                missingSkills.add(requiredSkill);
            }
        }

        List<CandidateMatchCriterion> criteria = new ArrayList<>();
        double skillPoints = scoreSkills(job, matchedSkills, criteria);
        double experiencePoints = scoreExperience(candidateSkills, job, criteria);
        double titlePoints = scoreTitle(preference, job, criteria);
        double locationPoints = scoreLocation(candidate, preference, job, criteria);
        double contractPoints = scoreContract(preference, job, criteria);
        double remotePoints = scoreRemote(preference, job, criteria);
        double salaryPoints = scoreSalary(preference, job, criteria);
        int total = (int) Math.round(skillPoints + experiencePoints + titlePoints + locationPoints
            + contractPoints + remotePoints + salaryPoints);

        List<String> strengths = new ArrayList<>(criteria.stream()
            .filter(criterion -> criterion.points() > 0
                && !criterion.status().equals("UNKNOWN")
                && !criterion.status().equals("NOT_CONFIGURED"))
            .map(CandidateMatchCriterion::explanation)
            .toList());
        List<String> gaps = new ArrayList<>();
        if (!missingSkills.isEmpty()) {
            gaps.add("Missing skills: " + String.join(", ", missingSkills));
        }
        Map<String, CandidateSkill> candidateSkillsByName = new HashMap<>();
        candidateSkills.forEach(skill -> candidateSkillsByName.put(normalizeSkill(skill.getName()), skill));
        matchedSkills.forEach(name -> {
            CandidateSkill skill = candidateSkillsByName.get(normalizeSkill(name));
            if (skill != null && skill.getYearsOfExperience() != null) {
                strengths.add(name + ": " + skill.getYearsOfExperience()
                    + " an(s) d'expérience, niveau " + skill.getProficiencyLevel() + ".");
            }
        });
        criteria.stream()
            .filter(criterion -> criterion.status().equals("NO_MATCH"))
            .map(CandidateMatchCriterion::explanation)
            .forEach(gaps::add);

        return new CandidateJobMatchResponse(
            candidate.getId(),
            JobResponse.from(job),
            total,
            minimumScore,
            total >= minimumScore,
            List.copyOf(matchedSkills),
            List.copyOf(missingSkills),
            List.copyOf(criteria),
            List.copyOf(strengths),
            List.copyOf(gaps)
        );
    }

    private double scoreSkills(
        Job job,
        Set<String> matchedSkills,
        List<CandidateMatchCriterion> criteria
    ) {
        Set<String> requiredSkills = safeSet(job.getRequiredSkills());
        if (requiredSkills.isEmpty()) {
            criteria.add(new CandidateMatchCriterion(
                "skills", "Compétences", SKILL_WEIGHT / 2, SKILL_WEIGHT,
                "UNKNOWN", "Aucune compétence requise détectée; score neutre."
            ));
            return SKILL_WEIGHT / 2;
        }
        double points = SKILL_WEIGHT * matchedSkills.size() / requiredSkills.size();
        String explanation = matchedSkills.isEmpty()
            ? "Aucune compétence requise ne correspond au profil."
            : matchedSkills.size() + " compétence(s) requise(s) sur "
                + requiredSkills.size() + " identifiée(s) dans le profil.";
        String status = matchedSkills.isEmpty() ? "NO_MATCH"
            : matchedSkills.size() == requiredSkills.size() ? "MATCH" : "PARTIAL";
        criteria.add(new CandidateMatchCriterion(
            "skills", "Compétences", points, SKILL_WEIGHT, status, explanation
        ));
        return points;
    }

    private double scoreExperience(
        List<CandidateSkill> candidateSkills,
        Job job,
        List<CandidateMatchCriterion> criteria
    ) {
        Matcher requirement = Pattern.compile(
            "(?i)(\\d{1,2})\\+?\\s+years?\\s+(?:of\\s+)?experience"
        ).matcher(job.getDescription() == null ? "" : job.getDescription());
        if (!requirement.find()) {
            criteria.add(new CandidateMatchCriterion(
                "experience", "Expérience", EXPERIENCE_WEIGHT / 2, EXPERIENCE_WEIGHT,
                "UNKNOWN", "Aucune durée d'expérience requise explicitement détectée; score neutre."
            ));
            return EXPERIENCE_WEIGHT / 2;
        }
        int requiredYears = Integer.parseInt(requirement.group(1));
        Integer recordedYears = candidateSkills.stream()
            .map(CandidateSkill::getYearsOfExperience)
            .filter(years -> years != null)
            .max(Integer::compareTo)
            .orElse(null);
        if (recordedYears == null) {
            criteria.add(new CandidateMatchCriterion(
                "experience", "Expérience", EXPERIENCE_WEIGHT / 2, EXPERIENCE_WEIGHT,
                "UNKNOWN", "Le profil ne contient pas d'années d'expérience vérifiables; score neutre."
            ));
            return EXPERIENCE_WEIGHT / 2;
        }
        double ratio = requiredYears == 0 ? 1 : Math.min(1, (double) recordedYears / requiredYears);
        double points = EXPERIENCE_WEIGHT * ratio;
        String status = ratio >= 1 ? "MATCH" : ratio == 0 ? "NO_MATCH" : "PARTIAL";
        String explanation = ratio >= 1
            ? "La durée demandée est atteinte selon le nombre d'années le plus élevé renseigné pour une compétence."
            : "Le nombre d'années le plus élevé renseigné pour une compétence est inférieur à la durée demandée.";
        criteria.add(new CandidateMatchCriterion(
            "experience", "Expérience", points, EXPERIENCE_WEIGHT, status, explanation
        ));
        return points;
    }

    private double scoreTitle(
        CandidatePreference preference,
        Job job,
        List<CandidateMatchCriterion> criteria
    ) {
        List<String> titles = preference == null ? List.of() : safeList(preference.getJobTitles());
        if (titles.isEmpty()) {
            criteria.add(new CandidateMatchCriterion(
                "title", "Intitulé", TITLE_WEIGHT / 2, TITLE_WEIGHT,
                "NOT_CONFIGURED", "Aucun intitulé préféré configuré; score neutre."
            ));
            return TITLE_WEIGHT / 2;
        }

        double similarity = titles.stream()
            .mapToDouble(title -> titleSimilarity(title, job.getTitle()))
            .max().orElse(0);
        double points = TITLE_WEIGHT * similarity;
        String status = similarity >= 0.75 ? "MATCH" : similarity > 0 ? "PARTIAL" : "NO_MATCH";
        String explanation = similarity >= 0.75
            ? "L'intitulé correspond à au moins un intitulé recherché."
            : similarity > 0
                ? "L'intitulé partage des termes avec les postes recherchés."
                : "L'intitulé ne correspond pas aux postes recherchés.";
        criteria.add(new CandidateMatchCriterion(
            "title", "Intitulé", points, TITLE_WEIGHT, status, explanation
        ));
        return points;
    }

    private double scoreLocation(
        CandidateProfile candidate,
        CandidatePreference preference,
        Job job,
        List<CandidateMatchCriterion> criteria
    ) {
        List<String> cities = new ArrayList<>(preference == null
            ? List.of()
            : safeList(preference.getPreferredCities()));
        if (cities.isEmpty() && candidate.getLocation() != null && !candidate.getLocation().isBlank()) {
            cities.add(candidate.getLocation());
        }
        if (job.getLocation() == null || job.getLocation().isBlank()) {
            criteria.add(new CandidateMatchCriterion(
                "location", "Localisation", LOCATION_WEIGHT / 2, LOCATION_WEIGHT,
                "UNKNOWN", "La localisation de l'offre n'est pas renseignée; score neutre."
            ));
            return LOCATION_WEIGHT / 2;
        }
        if (cities.isEmpty()) {
            criteria.add(new CandidateMatchCriterion(
                "location", "Localisation", LOCATION_WEIGHT / 2, LOCATION_WEIGHT,
                "NOT_CONFIGURED", "Aucune ville préférée configurée; score neutre."
            ));
            return LOCATION_WEIGHT / 2;
        }

        boolean matches = cities.stream().anyMatch(city ->
            job.getLocation().toLowerCase(Locale.ROOT).contains(city.toLowerCase(Locale.ROOT))
        );
        criteria.add(new CandidateMatchCriterion(
            "location", "Localisation", matches ? LOCATION_WEIGHT : 0, LOCATION_WEIGHT,
            matches ? "MATCH" : "NO_MATCH",
            matches ? "L'offre est située dans une ville préférée."
                : "La localisation de l'offre ne correspond pas aux villes préférées."
        ));
        return matches ? LOCATION_WEIGHT : 0;
    }

    private double scoreContract(
        CandidatePreference preference,
        Job job,
        List<CandidateMatchCriterion> criteria
    ) {
        List<ContractType> contracts = preference == null
            ? List.of()
            : safeList(preference.getContractTypes());
        ContractType jobContract = toContractType(job.getJobType());
        if (contracts.isEmpty() || jobContract == null) {
            criteria.add(new CandidateMatchCriterion(
                "contract", "Type de contrat", CONTRACT_WEIGHT / 2, CONTRACT_WEIGHT,
                contracts.isEmpty() ? "NOT_CONFIGURED" : "UNKNOWN",
                contracts.isEmpty() ? "Aucun type de contrat préféré configuré; score neutre."
                    : "Le type de contrat de l'offre ne peut pas être déterminé; score neutre."
            ));
            return CONTRACT_WEIGHT / 2;
        }
        boolean matches = contracts.contains(jobContract);
        criteria.add(new CandidateMatchCriterion(
            "contract", "Type de contrat", matches ? CONTRACT_WEIGHT : 0, CONTRACT_WEIGHT,
            matches ? "MATCH" : "NO_MATCH",
            matches ? "Le contrat correspond aux préférences."
                : "Le contrat ne correspond pas aux préférences."
        ));
        return matches ? CONTRACT_WEIGHT : 0;
    }

    private double scoreRemote(
        CandidatePreference preference,
        Job job,
        List<CandidateMatchCriterion> criteria
    ) {
        if (preference == null || !Boolean.TRUE.equals(preference.getRemotePreference())) {
            criteria.add(new CandidateMatchCriterion(
                "remote", "Télétravail", REMOTE_WEIGHT / 2, REMOTE_WEIGHT,
                "NOT_CONFIGURED", "Aucune préférence de télétravail configurée; score neutre."
            ));
            return REMOTE_WEIGHT / 2;
        }
        if (job.getWorkMode() == WorkMode.UNKNOWN || job.getWorkMode() == null) {
            criteria.add(new CandidateMatchCriterion(
                "remote", "Télétravail", REMOTE_WEIGHT / 2, REMOTE_WEIGHT,
                "UNKNOWN", "Le mode de travail de l'offre n'est pas renseigné; score neutre."
            ));
            return REMOTE_WEIGHT / 2;
        }
        boolean remote = job.getWorkMode() == WorkMode.REMOTE || job.getWorkMode() == WorkMode.HYBRID;
        criteria.add(new CandidateMatchCriterion(
            "remote", "Télétravail", remote ? REMOTE_WEIGHT : 0, REMOTE_WEIGHT,
            remote ? "MATCH" : "NO_MATCH",
            remote ? "L'offre permet le télétravail ou un mode hybride."
                : "L'offre est sur site, contrairement à la préférence télétravail."
        ));
        return remote ? REMOTE_WEIGHT : 0;
    }

    private double scoreSalary(
        CandidatePreference preference,
        Job job,
        List<CandidateMatchCriterion> criteria
    ) {
        BigDecimal minimumSalary = preference == null ? null : preference.getMinimumSalary();
        String desiredCurrency = preference == null ? null : preference.getSalaryCurrency();
        if (minimumSalary == null || desiredCurrency == null || desiredCurrency.isBlank()) {
            criteria.add(new CandidateMatchCriterion(
                "salary", "Salaire", SALARY_WEIGHT / 2, SALARY_WEIGHT,
                "NOT_CONFIGURED", "Aucun salaire minimum préféré configuré; score neutre."
            ));
            return SALARY_WEIGHT / 2;
        }
        if (job.getSalaryMin() == null && job.getSalaryMax() == null) {
            criteria.add(new CandidateMatchCriterion(
                "salary", "Salaire", SALARY_WEIGHT / 2, SALARY_WEIGHT,
                "UNKNOWN", "Le salaire de l'offre n'est pas renseigné; score neutre."
            ));
            return SALARY_WEIGHT / 2;
        }
        if (job.getSalaryCurrency() == null
            || !desiredCurrency.equalsIgnoreCase(job.getSalaryCurrency())) {
            criteria.add(new CandidateMatchCriterion(
                "salary", "Salaire", SALARY_WEIGHT / 2, SALARY_WEIGHT,
                "UNKNOWN", "La devise du salaire ne peut pas être comparée; score neutre."
            ));
            return SALARY_WEIGHT / 2;
        }

        BigDecimal maximum = job.getSalaryMax() == null ? job.getSalaryMin() : job.getSalaryMax();
        BigDecimal minimum = job.getSalaryMin() == null ? job.getSalaryMax() : job.getSalaryMin();
        boolean maximumMeets = maximum.compareTo(minimumSalary) >= 0;
        boolean minimumMeets = minimum.compareTo(minimumSalary) >= 0;
        double points = !maximumMeets ? 0 : minimumMeets ? SALARY_WEIGHT : SALARY_WEIGHT * 0.75;
        String status = !maximumMeets ? "NO_MATCH" : minimumMeets ? "MATCH" : "PARTIAL";
        String explanation = !maximumMeets
            ? "Le salaire maximum de l'offre est inférieur au minimum souhaité."
            : minimumMeets
                ? "La fourchette de salaire atteint le minimum souhaité."
                : "La fourchette de salaire chevauche le minimum souhaité.";
        criteria.add(new CandidateMatchCriterion(
            "salary", "Salaire", points, SALARY_WEIGHT, status, explanation
        ));
        return points;
    }

    private double titleSimilarity(String preferredTitle, String jobTitle) {
        Set<String> preferredTokens = tokens(preferredTitle);
        Set<String> actualTokens = tokens(jobTitle);
        if (preferredTokens.isEmpty() || actualTokens.isEmpty()) return 0;
        if (preferredTitle.trim().equalsIgnoreCase(jobTitle.trim())) return 1;
        long shared = preferredTokens.stream().filter(actualTokens::contains).count();
        double coverage = (double) shared / preferredTokens.size();
        return preferredTitle.toLowerCase(Locale.ROOT).contains(jobTitle.toLowerCase(Locale.ROOT))
            || jobTitle.toLowerCase(Locale.ROOT).contains(preferredTitle.toLowerCase(Locale.ROOT))
            ? Math.max(coverage, 0.8)
            : coverage;
    }

    private Set<String> tokens(String value) {
        Set<String> result = new LinkedHashSet<>();
        if (value == null) return result;
        for (String token : value.toLowerCase(Locale.ROOT).split("[^\\p{L}\\p{N}+#.]+")) {
            if (token.length() > 1) result.add(token);
        }
        return result;
    }

    private String normalizeSkill(String value) {
        if (value == null) return "";
        String normalized = value.toLowerCase(Locale.ROOT).trim();
        normalized = normalized.replace("nodejs", "node.js").replace("golang", "go");
        return normalized.replaceAll("\\s+", " ");
    }

    private ContractType toContractType(JobType jobType) {
        if (jobType == null) return null;
        return switch (jobType) {
            case CDI -> ContractType.CDI;
            case CDD -> ContractType.CDD;
            case FREELANCE -> ContractType.FREELANCE;
            default -> null;
        };
    }

    private Set<String> safeSet(Set<String> values) {
        return values == null ? Set.of() : values;
    }

    private <T> List<T> safeList(List<T> values) {
        return values == null ? List.of() : values;
    }

    private void validatePage(int page, int size) {
        if (page < 0) throw new IllegalArgumentException("Page must be greater than or equal to 0.");
        if (size < 1 || size > 100) throw new IllegalArgumentException("Page size must be between 1 and 100.");
    }
}
