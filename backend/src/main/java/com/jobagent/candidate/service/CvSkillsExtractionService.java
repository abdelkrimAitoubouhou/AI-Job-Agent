
package com.jobagent.candidate.service;

import org.springframework.stereotype.Service;

import java.util.*;
import java.util.regex.Pattern;

@Service
public class CvSkillsExtractionService {

    private static final Map<String, List<String>> SKILL_DICTIONARY =
            new LinkedHashMap<>();

    static {
        SKILL_DICTIONARY.put("BACKEND", List.of(
                "Java", "Spring Boot", "Spring Security",
                "Spring Data JPA", "Hibernate", "REST APIs"
        ));

        SKILL_DICTIONARY.put("FRONTEND", List.of(
                "ReactJS", "React", "Next.js",
                "Angular", "TypeScript", "Tailwind"
        ));

        SKILL_DICTIONARY.put("DATABASE", List.of(
                "PostgreSQL", "MySQL", "Redis"
        ));

        SKILL_DICTIONARY.put("ARCHITECTURE", List.of(
                "Microservices", "RabbitMQ", "Keycloak", "JWT"
        ));

        SKILL_DICTIONARY.put("DEVOPS_QA", List.of(
                "Docker", "GitLab CI/CD", "SonarQube",
                "JUnit", "Mockito", "CI/CD",
                "Swagger", "OpenAPI"
        ));

        SKILL_DICTIONARY.put("METHODOLOGIES", List.of(
                "Agile", "Scrum", "Clean Code"
        ));
    }

    public Map<String, List<String>> extractSkills(String cvText) {

        if (cvText == null || cvText.isBlank()) {
            return Collections.emptyMap();
        }

        Map<String, List<String>> extractedSkills =
                new LinkedHashMap<>();

        for (Map.Entry<String, List<String>> category :
                SKILL_DICTIONARY.entrySet()) {

            List<String> foundSkills = new ArrayList<>();

            for (String skill : category.getValue()) {

                String regex = "(?i)(?<![a-zA-Z0-9+#.])"
                        + Pattern.quote(skill)
                        + "(?![a-zA-Z0-9+#.])";

                if (Pattern.compile(regex).matcher(cvText).find()) {
                    foundSkills.add(skill);
                }
            }

            if (!foundSkills.isEmpty()) {
                extractedSkills.put(category.getKey(), foundSkills);
            }
        }

        return extractedSkills;
    }
}
