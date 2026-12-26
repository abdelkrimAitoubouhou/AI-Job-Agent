package com.jobagent.application.service;

import java.util.List;

public interface ApplicationContentGenerator {

    Content generate(Input input);

    record Input(
        String candidateName,
        String candidateLocation,
        List<String> candidateSkills,
        String cvText,
        String jobTitle,
        String companyName,
        String jobLocation,
        String jobDescription,
        List<String> requiredSkills,
        String language
    ) {}

    record Content(String tailoredResume, String coverLetter) {}
}
