package com.jobagent.job.service;

import com.jobagent.common.exception.ResourceNotFoundException;
import com.jobagent.company.entity.Company;
import com.jobagent.company.repository.CompanyRepository;
import com.jobagent.job.dto.JobRequest;
import com.jobagent.job.dto.JobResponse;
import com.jobagent.job.entity.Job;
import com.jobagent.job.entity.enums.JobStatus;
import com.jobagent.job.repository.JobRepository;
import com.jobagent.job.entity.enums.JobType;
import com.jobagent.job.entity.enums.WorkMode;
import com.jobagent.jobcollection.service.JobUrlNormalizer;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.LinkedHashSet;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.Locale;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional
public class JobService {

    private static final Set<String> ALLOWED_SORT_FIELDS =
        Set.of("title", "location", "createdAt", "updatedAt", "publishedAt", "expiresAt",
            "salaryMin", "salaryMax", "status", "jobType", "workMode");

    private final JobRepository jobRepository;
    private final CompanyRepository companyRepository;

    public JobResponse create(JobRequest request) {
        validateBusinessRules(request);
        Company company = findCompany(request.companyId());
        String sourceUrl = JobUrlNormalizer.normalize(request.sourceUrl());
        if (sourceUrl != null && jobRepository.existsBySourceUrl(sourceUrl)) {
            throw new IllegalArgumentException("A job with this source URL already exists.");
        }

        Job job = Job.builder()
            .title(request.title().trim())
            .description(request.description().trim())
            .company(company)
            .location(normalize(request.location()))
            .jobType(request.jobType())
            .workMode(request.workMode())
            .status(request.status() == null ? JobStatus.ACTIVE : request.status())
            .salaryMin(request.salaryMin())
            .salaryMax(request.salaryMax())
            .salaryCurrency(resolveSalaryCurrency(
                request.salaryMin(), request.salaryMax(), request.salaryCurrency()
            ))
            .requiredSkills(normalizeSkills(request.requiredSkills()))
            .sourceName(normalize(request.sourceName()))
            .sourceUrl(sourceUrl)
            .publishedAt(request.publishedAt())
            .expiresAt(request.expiresAt())
            .build();

        return JobResponse.from(jobRepository.save(job));
    }

    @Transactional(readOnly = true)
    public JobResponse getById(Long id) {
        return JobResponse.from(findJob(id));
    }

    @Transactional(readOnly = true)
    public Page<JobResponse> getAll(int page, int size, String sortBy, String direction) {
        validatePage(page, size, sortBy);
        Sort.Direction sortDirection = parseDirection(direction);
        Pageable pageable = PageRequest.of(page, size, Sort.by(sortDirection, sortBy));
        return jobRepository.findAll(pageable).map(JobResponse::from);
    }

    @Transactional(readOnly = true)
    public Page<JobResponse> search(
        String q, Long companyId, String location, JobType jobType,
        Set<JobType> jobTypes, WorkMode workMode, JobStatus status,
        BigDecimal salaryMin, BigDecimal salaryMax, String salaryCurrency,
        LocalDate publishedAfter, LocalDate publishedBefore, String skill,
        int page, int size, String sortBy, String direction
    ) {
        validatePage(page, size, sortBy);
        validateSearchFilters(salaryMin, salaryMax, salaryCurrency, publishedAfter, publishedBefore);
        if (companyId != null && !companyRepository.existsById(companyId)) {
            throw new ResourceNotFoundException("Company not found: " + companyId);
        }
        Pageable pageable = PageRequest.of(page, size,
            Sort.by(parseDirection(direction), sortBy));

        boolean filterByJobTypes = jobTypes != null && !jobTypes.isEmpty();
        Set<JobType> requestedJobTypes = filterByJobTypes
            ? jobTypes
            : EnumSet.allOf(JobType.class);
        return jobRepository.search(
            normalize(q), companyId, normalize(location),
            filterByJobTypes ? null : jobType, filterByJobTypes, requestedJobTypes,
            workMode, status, salaryMin, salaryMax, normalizeOptionalCurrency(salaryCurrency),
            publishedAfter == null ? null : publishedAfter.atStartOfDay(),
            publishedBefore == null ? null : publishedBefore.atTime(23, 59, 59, 999_999_000),
            normalize(skill), pageable
        ).map(JobResponse::from);
    }

    public JobResponse update(Long id, JobRequest request) {
        validateBusinessRules(request);
        Job job = findJob(id);
        Company company = findCompany(request.companyId());
        String sourceUrl = JobUrlNormalizer.normalize(request.sourceUrl());
        if (sourceUrl != null && jobRepository.existsBySourceUrlAndIdNot(sourceUrl, id)) {
            throw new IllegalArgumentException("A job with this source URL already exists.");
        }

        job.setTitle(request.title().trim());
        job.setDescription(request.description().trim());
        job.setCompany(company);
        job.setLocation(normalize(request.location()));
        job.setJobType(request.jobType());
        job.setWorkMode(request.workMode());
        if (request.status() != null) job.setStatus(request.status());
        job.setSalaryMin(request.salaryMin());
        job.setSalaryMax(request.salaryMax());
        job.setSalaryCurrency(resolveSalaryCurrency(
            request.salaryMin(), request.salaryMax(), request.salaryCurrency()
        ));
        job.getRequiredSkills().clear();
        job.getRequiredSkills().addAll(normalizeSkills(request.requiredSkills()));
        job.setSourceName(normalize(request.sourceName()));
        job.setSourceUrl(sourceUrl);
        job.setPublishedAt(request.publishedAt());
        job.setExpiresAt(request.expiresAt());

        return JobResponse.from(jobRepository.save(job));
    }

    public void delete(Long id) {
        jobRepository.delete(findJob(id));
    }

    public JobResponse changeStatus(Long id, JobStatus status) {
        if (status == null) {
            throw new IllegalArgumentException("Job status is required.");
        }
        Job job = findJob(id);
        job.setStatus(status);
        if (status == JobStatus.ACTIVE && job.getPublishedAt() == null) {
            job.setPublishedAt(LocalDateTime.now());
        }
        return JobResponse.from(jobRepository.save(job));
    }

    public int expireOldJobs() {
        List<Job> expiredJobs = jobRepository.findAllByStatusAndExpiresAtBefore(
            JobStatus.ACTIVE, LocalDate.now()
        );
        expiredJobs.forEach(job -> job.setStatus(JobStatus.EXPIRED));
        jobRepository.saveAll(expiredJobs);
        return expiredJobs.size();
    }

    private Job findJob(Long id) {
        return jobRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Job not found: " + id));
    }

    private Company findCompany(Long id) {
        return companyRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Company not found: " + id));
    }

    private void validateBusinessRules(JobRequest request) {
        BigDecimal min = request.salaryMin();
        BigDecimal max = request.salaryMax();
        if (min != null && max != null && min.compareTo(max) > 0) {
            throw new IllegalArgumentException("Minimum salary cannot exceed maximum salary.");
        }
        if (request.expiresAt() != null && request.publishedAt() != null
            && request.expiresAt().isBefore(request.publishedAt().toLocalDate())) {
            throw new IllegalArgumentException("Expiration date cannot be before publication date.");
        }
        boolean willBeActive = request.status() == null || request.status() == JobStatus.ACTIVE;
        if (willBeActive && request.expiresAt() != null
            && request.expiresAt().isBefore(LocalDate.now())) {
            throw new IllegalArgumentException("An active job cannot have an expiration date in the past.");
        }
    }

    private void validatePage(int page, int size, String sortBy) {
        if (page < 0) throw new IllegalArgumentException("Page must be greater than or equal to 0.");
        if (size < 1 || size > 100) throw new IllegalArgumentException("Page size must be between 1 and 100.");
        if (!ALLOWED_SORT_FIELDS.contains(sortBy)) throw new IllegalArgumentException("Invalid sort field.");
    }

    private void validateSearchFilters(
        BigDecimal salaryMin,
        BigDecimal salaryMax,
        String salaryCurrency,
        LocalDate publishedAfter,
        LocalDate publishedBefore
    ) {
        if ((salaryMin != null && salaryMin.signum() < 0)
            || (salaryMax != null && salaryMax.signum() < 0)) {
            throw new IllegalArgumentException("Salary filters must be greater than or equal to zero.");
        }
        if (salaryMin != null && salaryMax != null && salaryMin.compareTo(salaryMax) > 0) {
            throw new IllegalArgumentException("Minimum salary filter cannot exceed maximum salary filter.");
        }
        if ((salaryMin != null || salaryMax != null) && normalize(salaryCurrency) == null) {
            throw new IllegalArgumentException("Salary currency is required when filtering by salary.");
        }
        if (salaryCurrency != null && !salaryCurrency.isBlank()
            && !salaryCurrency.trim().matches("^[A-Za-z]{3}$")) {
            throw new IllegalArgumentException("Currency must be a 3-letter ISO code.");
        }
        if (publishedAfter != null && publishedBefore != null
            && publishedAfter.isAfter(publishedBefore)) {
            throw new IllegalArgumentException("Publication start date cannot be after end date.");
        }
    }

    private Sort.Direction parseDirection(String direction) {
        try {
            return Sort.Direction.fromString(direction == null ? "desc" : direction);
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("Sort direction must be 'asc' or 'desc'.");
        }
    }

    private String normalize(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private String normalizeCurrency(String currency) {
        return currency == null || currency.isBlank() ? "MAD" : currency.trim().toUpperCase(Locale.ROOT);
    }

    private String resolveSalaryCurrency(BigDecimal salaryMin, BigDecimal salaryMax, String currency) {
        return salaryMin == null && salaryMax == null ? null : normalizeCurrency(currency);
    }

    private String normalizeOptionalCurrency(String currency) {
        return currency == null || currency.isBlank() ? null : currency.trim().toUpperCase(Locale.ROOT);
    }

    private Set<String> normalizeSkills(Set<String> skills) {
        if (skills == null) return new LinkedHashSet<>();
        return skills.stream()
            .filter(s -> s != null && !s.isBlank())
            .map(String::trim)
            .map(s -> s.toLowerCase())
            .collect(Collectors.toCollection(LinkedHashSet::new));
    }
}
