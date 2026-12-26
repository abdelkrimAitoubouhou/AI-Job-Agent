package com.jobagent.jobcollection.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.jobagent.job.entity.enums.JobType;
import com.jobagent.job.entity.enums.WorkMode;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.time.LocalDateTime;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;
@Component
public class RemoteOkApiReader {
    private static final String API_URL = "https://remoteok.com/api";

    // Only technical terms are retained. Generic RemoteOK tags such as "ops",
    // "programming" and "technical" are intentionally excluded.
    private static final Map<String, String> TECHNICAL_SKILLS = technicalSkills();

    private final RestClient restClient = RestClient.builder()
            .defaultHeader("User-Agent", "AI-Job-Agent/1.0 (job aggregator)")
            .defaultHeader("Accept", "application/json")
            .build();
    private final ObjectMapper objectMapper;

    public RemoteOkApiReader(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public List<RssJobItem> read() {
        String body = restClient.get().uri(API_URL).retrieve().body(String.class);
        if (body == null || body.isBlank()) return List.of();

        try {
            JsonNode root = objectMapper.readTree(body);
            if (!root.isArray()) {
                throw new IllegalStateException("Remote OK API returned an unexpected JSON format.");
            }

            List<RssJobItem> jobs = new ArrayList<>();
            for (JsonNode node : root) {
                String id = text(node, "id");
                String title = text(node, "position");
                if (id == null || title == null || title.isBlank()) continue;

                String url = text(node, "url");
                if (url == null || url.isBlank()) url = "https://remoteok.com/remote-jobs/" + id;
                if (!url.startsWith("https://") && !url.startsWith("http://")) continue;

                String description = clean(text(node, "description"));
                String company = text(node, "company");
                List<String> skills = extractTechnicalSkills(title, description, node.path("tags"));
                JobType jobType = mapJobType(node, title, description);
                BigDecimal salaryMin = decimal(node, "salary_min");
                BigDecimal salaryMax = decimal(node, "salary_max");
                String salaryCurrency = JobCompensationParser.normalizeCurrency(
                    firstText(node, "salary_currency", "currency")
                );
                String expiresAt = firstText(node, "expires_at", "valid_through");

                jobs.add(new RssJobItem(
                        title.trim(), description, url, normalizeCompany(company),
                        parseDate(text(node, "date")), skills, jobType,
                        WorkMode.REMOTE, text(node, "location"),
                        salaryMin, salaryMax, salaryCurrency, parseLocalDate(expiresAt)
                ));
            }
            return jobs;
        } catch (Exception ex) {
            if (ex instanceof IllegalStateException illegalStateException) throw illegalStateException;
            throw new IllegalStateException("Unable to read Remote OK JSON API: " + ex.getMessage(), ex);
        }
    }

    private JobType mapJobType(JsonNode node, String title, String description) {
        String explicit = firstText(node, "employment_type", "job_type", "type", "commitment");
        String text = ((explicit == null ? "" : explicit) + " " + title + " "
                + (description == null ? "" : description)).toLowerCase(Locale.ROOT);

        if (containsAny(text, "internship", "intern ", "intern-", "stage")) return JobType.INTERNSHIP;
        if (containsAny(text, "freelance", "freelancer", "independent contractor")) return JobType.FREELANCE;
        if (containsAny(text, "temporary", "temp position", "interim")) return JobType.TEMPORARY;
        if (containsAny(text, "fixed-term", "fixed term", "cdd")) return JobType.CDD;
        if (containsAny(text, "permanent", "full-time permanent", "cdi")) return JobType.CDI;

        // Unknown contract type: do not invent a value.
        return JobType.UNKNOWN;
    }

    private boolean containsAny(String value, String... candidates) {
        for (String candidate : candidates) if (value.contains(candidate)) return true;
        return false;
    }

    private List<String> extractTechnicalSkills(String title, String description, JsonNode tagsNode) {
        StringBuilder searchable = new StringBuilder(title == null ? "" : title)
                .append(' ').append(description == null ? "" : description);
        if (tagsNode != null && tagsNode.isArray()) {
            tagsNode.forEach(tag -> { if (tag.isTextual()) searchable.append(' ').append(tag.asText()); });
        }
        String text = searchable.toString().toLowerCase(Locale.ROOT);
        List<String> result = new ArrayList<>();
        TECHNICAL_SKILLS.forEach((key, display) -> {
            String regex = "(?i)(?<![a-z0-9+#.])" + Pattern.quote(key)
                    + "(?![a-z0-9+#.])";
            if (Pattern.compile(regex).matcher(text).find()) result.add(display);
        });
        return result;
    }

    private static Map<String, String> technicalSkills() {
        Map<String, String> skills = new LinkedHashMap<>();
        String[][] entries = {
                {"spring boot", "Spring Boot"}, {"spring security", "Spring Security"},
                {"spring data jpa", "Spring Data JPA"}, {"hibernate", "Hibernate"},
                {"java", "Java"}, {"kotlin", "Kotlin"}, {"scala", "Scala"},
                {"javascript", "JavaScript"}, {"typescript", "TypeScript"},
                {"react", "React"}, {"reactjs", "ReactJS"}, {"next.js", "Next.js"},
                {"angular", "Angular"}, {"vue.js", "Vue.js"}, {"node.js", "Node.js"},
                {"python", "Python"}, {"django", "Django"}, {"fastapi", "FastAPI"},
                {"postgresql", "PostgreSQL"}, {"mysql", "MySQL"}, {"mongodb", "MongoDB"},
                {"redis", "Redis"}, {"elasticsearch", "Elasticsearch"},
                {"rabbitmq", "RabbitMQ"}, {"kafka", "Apache Kafka"},
                {"docker", "Docker"}, {"kubernetes", "Kubernetes"},
                {"aws", "AWS"}, {"azure", "Azure"}, {"gcp", "Google Cloud"},
                {"terraform", "Terraform"}, {"jenkins", "Jenkins"},
                {"gitlab ci/cd", "GitLab CI/CD"}, {"linux", "Linux"},
                {"git", "Git"}, {"maven", "Maven"}, {"gradle", "Gradle"},
                {"junit", "JUnit"}, {"mockito", "Mockito"},
                {"rest api", "REST API"}, {"graphql", "GraphQL"},
                {"microservices", "Microservices"}, {".net", ".NET"},
                {"c#", "C#"}, {"c++", "C++"}, {"golang", "Go"}, {"rust", "Rust"}
        };
        for (String[] entry : entries) skills.put(entry[0], entry[1]);
        return java.util.Collections.unmodifiableMap(skills);
    }

    private String normalizeCompany(String company) {
        if (company == null || company.isBlank()) return null;
        String value = company.trim().replaceAll("\\s+", " ");
        return value.length() > 150 ? value.substring(0, 150) : value;
    }

    private String firstText(JsonNode node, String... fields) {
        for (String field : fields) {
            String value = text(node, field);
            if (value != null && !value.isBlank()) return value;
        }
        return null;
    }

    private String text(JsonNode node, String field) {
        JsonNode value = node.get(field);
        return value == null || value.isNull() || !value.isValueNode() ? null : value.asText();
    }

    private BigDecimal decimal(JsonNode node, String field) {
        JsonNode value = node.get(field);
        if (value == null || value.isNull()) return null;
        try {
            return new BigDecimal(value.asText().replace(",", ""));
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    private LocalDate parseLocalDate(String value) {
        if (value == null || value.isBlank()) return null;
        try { return OffsetDateTime.parse(value).toLocalDate(); }
        catch (Exception ignored) {
            try { return LocalDate.parse(value); }
            catch (Exception ignoredDate) { return null; }
        }
    }

    private String clean(String html) {
        if (html == null) return null;
        return html.replaceAll("(?is)<script[^>]*>.*?</script>", " ")
                .replaceAll("(?is)<style[^>]*>.*?</style>", " ")
                .replaceAll("<[^>]*>", " ")
                .replace("&nbsp;", " ").replace("&amp;", "&")
                .replace("&lt;", "<").replace("&gt;", ">")
                .replaceAll("\\s+", " ").trim();
    }

    private LocalDateTime parseDate(String value) {
        if (value == null || value.isBlank()) return null;
        try { return OffsetDateTime.parse(value).withOffsetSameInstant(java.time.ZoneOffset.UTC).toLocalDateTime(); }
        catch (Exception ignored) { return null; }
    }
}
