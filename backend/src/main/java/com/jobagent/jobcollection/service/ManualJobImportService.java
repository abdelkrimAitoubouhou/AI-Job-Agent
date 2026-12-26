package com.jobagent.jobcollection.service;

import com.jobagent.company.entity.Company;
import com.jobagent.company.repository.CompanyRepository;
import com.jobagent.common.exception.ExternalJobPageException;
import com.jobagent.job.dto.JobResponse;
import com.jobagent.job.entity.Job;
import com.jobagent.job.entity.enums.JobStatus;
import com.jobagent.job.entity.enums.JobType;
import com.jobagent.job.entity.enums.WorkMode;
import com.jobagent.job.repository.JobRepository;
import com.jobagent.jobcollection.dto.JobImportRequest;
import com.jobagent.jobcollection.dto.JobImportResponse;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestClient;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.util.HtmlUtils;

import java.net.InetAddress;
import java.net.http.HttpClient;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.LocalDate;
import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.LinkedHashSet;
import java.util.HashSet;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
@RequiredArgsConstructor
public class ManualJobImportService {

    private static final int MAX_REDIRECTS = 5;
    private static final int MAX_PAGE_SIZE_BYTES = 2 * 1024 * 1024;

    private final JobRepository jobRepository;
    private final CompanyRepository companyRepository;
    private final ObjectMapper objectMapper;
    private final RestClient restClient = createRestClient();

    private RestClient createRestClient() {
        JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory(
            HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(5))
                .followRedirects(HttpClient.Redirect.NEVER)
                .build()
        );
        requestFactory.setReadTimeout(Duration.ofSeconds(15));
        return RestClient.builder()
            .requestFactory(requestFactory)
            .defaultHeader("User-Agent", "AI-Job-Agent/1.0")
            .defaultHeader("Accept", "text/html,application/xhtml+xml")
            .build();
    }

    @Transactional
    public JobImportResponse importUrl(JobImportRequest request) {
        String canonicalUrl = JobUrlNormalizer.normalize(request.url());
        validatePublicUrl(canonicalUrl);

        Job existing = jobRepository.findBySourceUrl(canonicalUrl).orElse(null);
        if (existing != null) return new JobImportResponse(JobResponse.from(existing), false);

        FetchedPage page;
        try {
            page = fetchPage(canonicalUrl);
        } catch (ExternalJobPageException ex) {
            if (!hasManualJobDetails(request)) throw ex;
            page = new FetchedPage("", canonicalUrl);
        }

        String finalUrl = JobUrlNormalizer.normalize(page.url());
        Job existingAtDestination = jobRepository.findBySourceUrl(finalUrl).orElse(null);
        if (existingAtDestination != null) {
            return new JobImportResponse(JobResponse.from(existingAtDestination), false);
        }

        ImportedJob imported = page.html().isBlank()
            ? emptyImportedJob()
            : extract(page.html(), finalUrl);
        String title = limit(firstText(request.title(), imported.title()), 200);
        String description = firstText(request.description(), imported.description());
        if (title == null || description == null) {
            throw unreadablePage(finalUrl);
        }
        String companyName = limit(
            firstText(request.companyName(), imported.companyName(), hostName(finalUrl)), 150
        );
        Company company = companyRepository.findByNameIgnoreCase(companyName)
            .orElseGet(() -> companyRepository.save(Company.builder()
                .name(companyName)
                .website(hostUrl(finalUrl))
                .industry("Technology")
                .location(limit(firstText(request.location(), imported.location(), null), 100))
                .build()));

        JobType jobType = request.jobType() != null
            ? request.jobType()
            : firstNonNull(imported.jobType(), detectJobType(imported.title(), imported.description()));
        WorkMode workMode = request.workMode() != null
            ? request.workMode()
            : imported.workMode() == null ? WorkMode.UNKNOWN : imported.workMode();

        Job job = Job.builder()
            .title(title)
            .description(description)
            .company(company)
            .location(limit(firstText(request.location(), imported.location(), null), 150))
            .jobType(jobType)
            .workMode(workMode)
            .status(imported.expiresAt() != null && imported.expiresAt().isBefore(LocalDate.now())
                ? JobStatus.EXPIRED : JobStatus.ACTIVE)
            .salaryMin(imported.salaryMin())
            .salaryMax(imported.salaryMax())
            .salaryCurrency(imported.salaryCurrency())
            .requiredSkills(new LinkedHashSet<>(imported.skills()))
            .sourceName(limit(hostName(finalUrl), 100))
            .sourceUrl(finalUrl)
            .publishedAt(imported.publishedAt())
            .expiresAt(imported.expiresAt())
            .build();

        return new JobImportResponse(JobResponse.from(jobRepository.save(job)), true);
    }

    private FetchedPage fetchPage(String initialUrl) {
        String currentUrl = initialUrl;
        Set<String> visited = new HashSet<>();

        for (int redirect = 0; redirect <= MAX_REDIRECTS; redirect++) {
            currentUrl = JobUrlNormalizer.normalize(currentUrl);
            validatePublicUrl(currentUrl);
            if (!visited.add(currentUrl)) {
                throw new ExternalJobPageException("The job link contains a redirect loop.");
            }

            final String requestUrl = currentUrl;
            FetchResponse response;
            try {
                response = restClient.get()
                    .uri(requestUrl)
                    .exchange((request, clientResponse) -> new FetchResponse(
                        clientResponse.getStatusCode().value(),
                        clientResponse.getHeaders().getLocation(),
                        readPageBody(clientResponse)
                    ));
            } catch (ExternalJobPageException ex) {
                throw ex;
            } catch (Exception ex) {
                throw new ExternalJobPageException(
                    "The job site could not be read. It may require sign-in or block automated access.",
                    ex
                );
            }

            if (response.status() >= 300 && response.status() < 400) {
                if (response.location() == null) {
                    throw new ExternalJobPageException("The job site returned a redirect without a destination.");
                }
                if (redirect == MAX_REDIRECTS) {
                    throw new ExternalJobPageException("The job link redirected too many times.");
                }
                try {
                    currentUrl = URI.create(requestUrl).resolve(response.location()).toString();
                    currentUrl = JobUrlNormalizer.normalize(currentUrl);
                } catch (IllegalArgumentException ex) {
                    throw new ExternalJobPageException("The job link redirected to an invalid URL.", ex);
                }
                continue;
            }
            if (response.status() < 200 || response.status() >= 300) {
                throw new ExternalJobPageException(
                    "The job site returned HTTP " + response.status()
                        + ". It may require sign-in or block automated access."
                );
            }
            if (response.body() == null || response.body().isBlank()) {
                throw unreadablePage(currentUrl);
            }
            return new FetchedPage(response.body(), currentUrl);
        }
        throw new ExternalJobPageException("The job link redirected too many times.");
    }

    private String readPageBody(org.springframework.http.client.ClientHttpResponse response) throws IOException {
        long contentLength = response.getHeaders().getContentLength();
        if (contentLength > MAX_PAGE_SIZE_BYTES) {
            throw new ExternalJobPageException("The job page is too large to import.");
        }
        byte[] body = response.getBody().readNBytes(MAX_PAGE_SIZE_BYTES + 1);
        if (body.length > MAX_PAGE_SIZE_BYTES) {
            throw new ExternalJobPageException("The job page is too large to import.");
        }
        return new String(body, StandardCharsets.UTF_8);
    }

    private boolean hasManualJobDetails(JobImportRequest request) {
        return request.title() != null && !request.title().isBlank()
            && request.description() != null && !request.description().isBlank();
    }

    private ImportedJob emptyImportedJob() {
        return new ImportedJob(null, null, null, null, null, Set.of(), null, null, null, null);
    }

    private ExternalJobPageException unreadablePage(String url) {
        return new ExternalJobPageException(
            "No readable job details were found at " + url
                + ". LinkedIn and other job sites may require sign-in or block automated access. "
                + "Provide title and description to import the link manually."
        );
    }

    private String hostName(String url) {
        try {
            URI uri = URI.create(url);
            return uri.getHost();
        } catch (Exception ex) {
            return null;
        }
    }

    private void validatePublicUrl(String url) {
        try {
            URI uri = URI.create(url);
            for (InetAddress address : InetAddress.getAllByName(uri.getHost())) {
                if (address.isLoopbackAddress() || address.isSiteLocalAddress()
                    || address.isLinkLocalAddress() || address.isAnyLocalAddress()
                    || address.isMulticastAddress()) {
                    throw new IllegalArgumentException("Private or local URLs are not allowed.");
                }
            }
        } catch (IllegalArgumentException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new ExternalJobPageException("Unable to resolve the job site URL.", ex);
        }
    }

    private ImportedJob extract(String html, String url) {
        Matcher jsonLdMatcher = Pattern.compile(
            "(?is)<script[^>]+type=[\"']application/ld\\+json[\"'][^>]*>(.*?)</script>"
        ).matcher(html);
        while (jsonLdMatcher.find()) {
            try {
                JsonNode root = objectMapper.readTree(jsonLdMatcher.group(1));
                JsonNode job = findJobPosting(root);
                if (job != null) {
                    return new ImportedJob(
                        clean(firstText(text(job, "title"), meta(html, "og:title"), title(html))),
                        clean(firstText(text(job, "description"), meta(html, "description"))),
                        clean(companyName(job, html)),
                        jobLocation(job),
                        extractJobType(text(job, "employmentType")),
                        extractSkills(text(job, "title") + " " + text(job, "description")),
                        jobWorkMode(job, text(job, "title") + " " + text(job, "description")),
                        extractCompensation(job),
                        parseExpiration(text(job, "validThrough")),
                        parsePublishedAt(text(job, "datePosted"))
                    );
                }
            } catch (Exception ignored) {
                // Continue through the page's JSON-LD blocks and metadata fallbacks.
            }
        }

        String title = firstText(meta(html, "og:title"), title(html));
        String description = firstText(meta(html, "og:description"), meta(html, "description"));
        String combined = title + " " + description + " " + Objects.toString(meta(html, "job:salary"), "");
        JobCompensationParser.Compensation compensation = textCompensation(combined);
        return new ImportedJob(
            clean(title),
            clean(description),
            firstText(meta(html, "job:company"), hostName(url)),
            firstText(meta(html, "job:location"), null),
            detectJobType(title, description),
            extractSkills(combined),
            detectWorkMode(combined),
            compensation,
            parseExpiration(meta(html, "job:expires")),
            parsePublishedAt(firstText(meta(html, "article:published_time"), meta(html, "datePublished")))
        );
    }

    private JsonNode findJobPosting(JsonNode node) {
        if (node.isArray()) {
            for (JsonNode child : node) {
                JsonNode result = findJobPosting(child);
                if (result != null) return result;
            }
        } else if (node.isObject()) {
            JsonNode type = node.get("@type");
            if (type != null && type.asText().toLowerCase(Locale.ROOT).contains("jobposting")) return node;
            for (JsonNode child : node) {
                JsonNode result = findJobPosting(child);
                if (result != null) return result;
            }
        }
        return null;
    }

    private String meta(String html, String name) {
        Matcher property = Pattern.compile(
            "(?is)<meta[^>]+(?:property|name)=[\"']" + Pattern.quote(name) + "[\"'][^>]+content=[\"']([^\"']*)"
        ).matcher(html);
        if (property.find()) return property.group(1);
        Matcher reversed = Pattern.compile(
            "(?is)<meta[^>]+content=[\"']([^\"']*)[\"'][^>]+(?:property|name)=[\"']" + Pattern.quote(name) + "[\"']"
        ).matcher(html);
        return reversed.find() ? reversed.group(1) : null;
    }

    private String title(String html) {
        Matcher matcher = Pattern.compile("(?is)<title[^>]*>(.*?)</title>").matcher(html);
        return matcher.find() ? matcher.group(1) : null;
    }

    private String text(JsonNode node, String field) {
        if (node == null) return null;
        JsonNode value = node.get(field);
        if (value == null || value.isNull()) return null;
        if (value.isTextual()) return value.asText();
        if (value.isArray()) {
            StringBuilder result = new StringBuilder();
            for (JsonNode item : value) {
                if (!result.isEmpty()) result.append(' ');
                result.append(item.isObject() && item.has("name") ? item.get("name").asText() : item.asText());
            }
            return result.toString();
        }
        if (value.isObject()) {
            if (value.has("name")) return value.get("name").asText();
            if (value.has("address")) return value.get("address").asText();
        }
        return value.asText();
    }

    private String companyName(JsonNode job, String html) {
        JsonNode hiringOrganization = job.get("hiringOrganization");
        if (hiringOrganization != null) {
            if (hiringOrganization.isObject() && hiringOrganization.has("name")) {
                return hiringOrganization.get("name").asText();
            }
            if (hiringOrganization.isTextual()) return hiringOrganization.asText();
        }
        return meta(html, "og:site_name");
    }

    private String jobLocation(JsonNode job) {
        JsonNode location = job.get("jobLocation");
        if (location == null) return null;
        if (location.isArray()) location = location.isEmpty() ? null : location.get(0);
        if (location == null) return null;
        JsonNode address = location.get("address");
        if (address == null || !address.isObject()) return text(location, "name");
        return firstText(
            text(address, "addressLocality"),
            text(address, "addressRegion"),
            text(address, "addressCountry"),
            text(address, "streetAddress")
        );
    }

    private WorkMode jobWorkMode(JsonNode job, String searchableText) {
        String locationType = text(job, "jobLocationType");
        if (locationType != null && locationType.toUpperCase(Locale.ROOT).contains("TELECOMMUTE")) {
            return WorkMode.REMOTE;
        }
        return detectWorkMode(searchableText);
    }

    private JobCompensationParser.Compensation extractCompensation(JsonNode job) {
        JsonNode baseSalary = job.get("baseSalary");
        if (baseSalary == null || !baseSalary.isObject()) {
            return textCompensation(text(job, "description"));
        }

        JsonNode salaryValue = baseSalary.get("value");
        JsonNode range = salaryValue != null && salaryValue.isObject() ? salaryValue : baseSalary;
        BigDecimal min = decimal(range.get("minValue"));
        BigDecimal max = decimal(range.get("maxValue"));
        if (salaryValue != null && salaryValue.isValueNode()) min = decimal(salaryValue);
        if (min == null) min = decimal(range.get("value"));
        String currency = JobCompensationParser.normalizeCurrency(text(baseSalary, "currency"));
        if (min == null || currency == null || (max != null && min.compareTo(max) > 0)) {
            return textCompensation(text(job, "description"));
        }
        return new JobCompensationParser.Compensation(min, max, currency);
    }

    private JobCompensationParser.Compensation textCompensation(String text) {
        return JobCompensationParser.parse(text);
    }

    private BigDecimal decimal(JsonNode value) {
        if (value == null || value.isNull()) return null;
        try {
            return new BigDecimal(value.asText().replace(",", ""));
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    private LocalDate parseExpiration(String value) {
        if (value == null || value.isBlank()) return null;
        try { return LocalDate.parse(value.substring(0, Math.min(10, value.length()))); }
        catch (Exception ex) { return null; }
    }

    private LocalDateTime parsePublishedAt(String value) {
        if (value == null || value.isBlank()) return null;
        try { return OffsetDateTime.parse(value).withOffsetSameInstant(java.time.ZoneOffset.UTC).toLocalDateTime(); }
        catch (Exception ignored) {
            try { return LocalDateTime.parse(value); }
            catch (Exception ignoredDateTime) {
                try { return LocalDate.parse(value).atStartOfDay(); }
                catch (Exception ignoredDate) { return null; }
            }
        }
    }

    private String clean(String value) {
        if (value == null) return null;
        String result = HtmlUtils.htmlUnescape(value
            .replaceAll("(?is)<script[^>]*>.*?</script>", " ")
            .replaceAll("(?is)<style[^>]*>.*?</style>", " ")
            .replaceAll("<[^>]*>", " "))
            .replaceAll("\\s+", " ").trim();
        return result.isBlank() ? null : result;
    }

    private String firstText(String... values) {
        for (String value : values) {
            if (value != null && !value.isBlank()) return value.trim();
        }
        return null;
    }

    private String limit(String value, int maxLength) {
        return value == null || value.length() <= maxLength
            ? value
            : value.substring(0, maxLength);
    }

    private <T> T firstNonNull(T first, T second) {
        return first != null ? first : second;
    }

    private String hostUrl(String url) {
        try {
            URI uri = URI.create(url);
            return uri.getScheme() + "://" + uri.getHost();
        } catch (Exception ex) {
            return null;
        }
    }

    private JobType extractJobType(String value) {
        if (value == null) return null;
        String text = value.toLowerCase(Locale.ROOT);
        if (text.contains("intern")) return JobType.INTERNSHIP;
        if (text.contains("freelance")) return JobType.FREELANCE;
        if (text.contains("temporary")) return JobType.TEMPORARY;
        if (text.contains("contract")) return JobType.CDD;
        if (text.contains("full") || text.contains("permanent")) return JobType.CDI;
        return null;
    }

    private JobType detectJobType(String title, String description) {
        String text = ((title == null ? "" : title) + " " + (description == null ? "" : description)).toLowerCase(Locale.ROOT);
        if (text.contains("intern") || text.contains("stage")) return JobType.INTERNSHIP;
        if (text.contains("freelance")) return JobType.FREELANCE;
        if (text.contains("temporary")) return JobType.TEMPORARY;
        if (text.contains("cdd") || text.contains("fixed-term")) return JobType.CDD;
        if (text.contains("cdi") || text.contains("full-time") || text.contains("permanent")) return JobType.CDI;
        return JobType.UNKNOWN;
    }

    private WorkMode detectWorkMode(String text) {
        String value = text == null ? "" : text.toLowerCase(Locale.ROOT);
        if (value.contains("remote")) return WorkMode.REMOTE;
        if (value.contains("hybrid")) return WorkMode.HYBRID;
        if (value.contains("on-site") || value.contains("onsite") || value.contains("office")) return WorkMode.ON_SITE;
        return WorkMode.UNKNOWN;
    }

    private Set<String> extractSkills(String text) {
        Set<String> result = new LinkedHashSet<>();
        if (text == null) return result;
        String lower = text.toLowerCase(Locale.ROOT);
        String[] skills = {
            "java", "spring boot", "spring security", "hibernate", "jpa",
            "postgresql", "mysql", "mongodb", "redis", "javascript", "typescript",
            "react", "angular", "vue", "node.js", "python", "docker", "kubernetes",
            "aws", "azure", "gcp", "git", "jenkins", "terraform", "graphql",
            "rest api", "microservices", "machine learning", "tensorflow", "pytorch"
        };
        for (String skill : skills) {
            if (Pattern.compile("(?<![a-z0-9])" + Pattern.quote(skill) + "(?![a-z0-9])")
                .matcher(lower).find()) {
                result.add(skill);
            }
        }
        return result;
    }

    private record ImportedJob(
        String title,
        String description,
        String companyName,
        String location,
        JobType jobType,
        Set<String> skills,
        WorkMode workMode,
        JobCompensationParser.Compensation compensation,
        LocalDate expiresAt,
        LocalDateTime publishedAt
    ) {
        BigDecimal salaryMin() {
            return compensation == null ? null : compensation.min();
        }
        BigDecimal salaryMax() {
            return compensation == null ? null : compensation.max();
        }
        String salaryCurrency() {
            return compensation == null ? null : compensation.currency();
        }
    }

    private record FetchedPage(String html, String url) {}

    private record FetchResponse(int status, URI location, String body) {}
}
