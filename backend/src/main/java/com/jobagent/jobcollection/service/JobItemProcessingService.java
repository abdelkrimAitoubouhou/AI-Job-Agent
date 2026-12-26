
package com.jobagent.jobcollection.service;

import com.jobagent.company.entity.Company;
import com.jobagent.company.repository.CompanyRepository;
import com.jobagent.job.entity.Job;
import com.jobagent.job.entity.enums.JobStatus;
import com.jobagent.job.entity.enums.JobType;
import com.jobagent.job.entity.enums.WorkMode;
import com.jobagent.job.repository.JobRepository;
import com.jobagent.jobcollection.entity.JobSource;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import com.jobagent.jobcollection.repository.JobSourceRepository;

import java.util.LinkedHashSet;
import java.util.Objects;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class JobItemProcessingService {

    private final JobRepository jobRepository;
    private final CompanyRepository companyRepository;
    private final JobSourceRepository sourceRepository;

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public ProcessingResult process(Long sourceId, RssJobItem item) {
        JobSource source = sourceRepository.findById(sourceId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Job source not found: " + sourceId
                ));

        if (item.title() == null || item.title().isBlank()) {
            throw new IllegalArgumentException("Job title is empty");
        }

        if (item.link() == null || item.link().isBlank()) {
            throw new IllegalArgumentException("Job source URL is empty");
        }

        String sourceUrl = JobUrlNormalizer.normalize(item.link());
        Job existing = jobRepository.findBySourceUrl(sourceUrl)
                .orElse(null);

        Company company = resolveCompany(source, item);

        String title = item.title().substring(
                0, Math.min(200, item.title().length())
        );

        Set<String> skills = extractTechnicalSkills(
                item.skills(), item.title(), item.description()
        );

        JobType detectedJobType = item.jobType() != null && item.jobType() != JobType.UNKNOWN
                ? item.jobType()
                : detectJobType(item.title(), item.description());
        JobType jobType = detectedJobType == JobType.UNKNOWN
                ? source.getDefaultJobType()
                : detectedJobType;
        WorkMode workMode = item.workMode() != null
                ? item.workMode()
                : source.getDefaultWorkMode();
        String location = item.location() == null || item.location().isBlank()
                ? source.getLocation()
                : item.location().trim();

        if (existing != null) {
            boolean changed = false;
            if (!existing.getTitle().equals(title)) changed = true;
            String description = item.description() == null || item.description().isBlank()
                    ? title : item.description();
            if (!existing.getDescription().equals(description)) changed = true;
            if (!existing.getCompany().equals(company)) changed = true;
            if (existing.getLocation() == null
                    ? location != null
                    : !existing.getLocation().equals(location)) changed = true;
            if (existing.getJobType() != jobType) changed = true;
            if (existing.getWorkMode() != workMode) changed = true;
            if (!existing.getRequiredSkills().equals(skills)) changed = true;
            if (!Objects.equals(existing.getSourceName(), source.getName())) changed = true;
            if (item.publishedAt() != null
                    && !Objects.equals(existing.getPublishedAt(), item.publishedAt())) changed = true;
            if ((item.salaryMin() != null || item.salaryMax() != null)
                    && (!Objects.equals(existing.getSalaryMin(), item.salaryMin())
                    || !Objects.equals(existing.getSalaryMax(), item.salaryMax())
                    || (item.salaryCurrency() != null
                    && !Objects.equals(existing.getSalaryCurrency(), item.salaryCurrency())))) changed = true;
            if (item.expiresAt() != null && !Objects.equals(existing.getExpiresAt(), item.expiresAt())) changed = true;
            if (item.expiresAt() != null && item.expiresAt().isBefore(java.time.LocalDate.now())
                    && existing.getStatus() != JobStatus.EXPIRED) changed = true;
            if (item.expiresAt() != null && !item.expiresAt().isBefore(java.time.LocalDate.now())
                    && existing.getStatus() == JobStatus.EXPIRED) changed = true;
            existing.setTitle(title);
            existing.setDescription(description);
            existing.setCompany(company);
            existing.setLocation(location);
            existing.setJobType(jobType);
            existing.setWorkMode(workMode);
            existing.setRequiredSkills(new LinkedHashSet<>(skills));
            existing.setSourceName(source.getName());
            if (item.salaryMin() != null || item.salaryMax() != null) {
                existing.setSalaryMin(item.salaryMin());
                existing.setSalaryMax(item.salaryMax());
                if (item.salaryCurrency() != null) existing.setSalaryCurrency(item.salaryCurrency());
            }

            if (item.publishedAt() != null) {
                existing.setPublishedAt(item.publishedAt());
            }
            if (item.expiresAt() != null) {
                existing.setExpiresAt(item.expiresAt());
                if (item.expiresAt().isBefore(java.time.LocalDate.now())) {
                    existing.setStatus(JobStatus.EXPIRED);
                } else if (existing.getStatus() == JobStatus.EXPIRED) {
                    existing.setStatus(JobStatus.ACTIVE);
                }
            }

            jobRepository.save(existing);
            return changed ? ProcessingResult.UPDATED : ProcessingResult.DUPLICATE;
        }

        Job job = Job.builder()
                .title(title)
                .description(
                        item.description() == null || item.description().isBlank()
                                ? title : item.description()
                )
                .company(company)
                .location(location)
                .jobType(jobType)
                .workMode(workMode)
                .status(item.expiresAt() != null && item.expiresAt().isBefore(java.time.LocalDate.now())
                        ? JobStatus.EXPIRED : JobStatus.ACTIVE)
                .salaryMin(item.salaryMin())
                .salaryMax(item.salaryMax())
                .salaryCurrency(item.salaryCurrency())
                .requiredSkills(new LinkedHashSet<>(skills))
                .sourceName(source.getName())
                .sourceUrl(sourceUrl)
                .publishedAt(item.publishedAt())
                .expiresAt(item.expiresAt())
                .build();

        jobRepository.save(job);

        return ProcessingResult.CREATED;
    }

    private Company resolveCompany(JobSource source, RssJobItem item) {

        String name = item.companyName();

        if (name != null && !name.isBlank()) {
            String normalized = name.trim();
            String companyName = normalized.substring(
                    0, Math.min(150, normalized.length())
            );

            return companyRepository.findByNameIgnoreCase(companyName)
                    .orElseGet(() -> companyRepository.save(
                            Company.builder()
                                    .name(companyName)
                                    .location(source.getLocation())
                                    .industry("Technology")
                                    .build()
                    ));
        }

        if (source.getDefaultCompany() != null) {
            return source.getDefaultCompany();
        }

        String fallback = source.getName();

        return companyRepository.findByNameIgnoreCase(fallback)
                .orElseGet(() -> companyRepository.save(
                        Company.builder()
                                .name(fallback)
                                .location(source.getLocation())
                                .industry("Job listing source")
                                .build()
                ));
    }

    private JobType detectJobType(String title, String description) {

        String text = (
                (title == null ? "" : title) + " " +
                        (description == null ? "" : description)
        ).toLowerCase(Locale.ROOT);

        if (containsAny(text, "intern", "internship", "stage", "trainee"))
            return JobType.INTERNSHIP;

        if (containsAny(text, "freelance", "freelancer", "independent contractor"))
            return JobType.FREELANCE;

        if (containsAny(text, "temporary", "temp position", "seasonal"))
            return JobType.TEMPORARY;

        if (containsAny(text, "fixed-term", "fixed term", "cdd"))
            return JobType.CDD;

        if (containsAny(text, "full-time", "full time", "permanent", " cdi "))
            return JobType.CDI;

        return JobType.UNKNOWN;
    }

    private boolean containsAny(String text, String... values) {
        for (String value : values) {
            if (text.contains(value)) return true;
        }
        return false;
    }

    private Set<String> extractTechnicalSkills(
            java.util.List<String> tags,
            String title,
            String description
    ) {
        Set<String> technicalSkills = Set.of(
                "java", "spring", "spring boot", "spring framework",
                "spring security", "hibernate", "jpa", "sql",
                "postgresql", "mysql", "mongodb", "redis",
                "javascript", "typescript", "react", "angular",
                "vue", "node.js", "nodejs", "html", "css",
                "tailwind", "docker", "kubernetes", "aws", "azure",
                "gcp", "git", "github", "gitlab", "jenkins",
                "maven", "gradle", "rabbitmq", "kafka",
                "rest api", "graphql", "microservices", "linux",
                "python", "c++", "c#", ".net", "php", "laravel",
                "django", "flask", "fastapi", "golang", "rust",
                "ruby", "rails", "swift", "kotlin", "android",
                "ios", "terraform", "ansible", "prometheus",
                "grafana", "elasticsearch", "opensearch", "spark",
                "hadoop", "machine learning", "deep learning",
                "pytorch", "tensorflow"
        );

        String combined = (
                (title == null ? "" : title) + " " +
                        (description == null ? "" : description) + " " +
                        (tags == null ? "" : String.join(" ", tags))
        ).toLowerCase(Locale.ROOT);

        return technicalSkills.stream()
                .filter(skill -> Pattern.compile(
                        "(?<![a-z0-9])" + Pattern.quote(skill) + "(?![a-z0-9])"
                ).matcher(combined).find())
                .map(skill -> {
                    if (skill.equals("golang")) return "Go";
                    if (skill.equals("spring")) return "Spring";
                    if (skill.equals("spring boot")) return "Spring Boot";
                    if (skill.equals("node.js") || skill.equals("nodejs")) return "Node.js";
                    if (skill.equals("rest api")) return "REST API";
                    if (skill.equals("c++")) return "C++";
                    if (skill.equals("c#")) return "C#";
                    return skill.substring(0, 1).toUpperCase(Locale.ROOT)
                            + skill.substring(1);
                })
                .collect(Collectors.toCollection(LinkedHashSet::new));
    }

    public enum ProcessingResult {
        CREATED,
        UPDATED,
        DUPLICATE
    }
}
