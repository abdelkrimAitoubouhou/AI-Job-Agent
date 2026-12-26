package com.jobagent.candidate.dto;

import com.jobagent.job.dto.JobResponse;

import java.util.List;

public record CandidateJobMatchResponse(
    Long candidateId,
    JobResponse job,
    int score,
    int minimumMatchScore,
    boolean meetsMinimumScore,
    List<String> matchedSkills,
    List<String> missingSkills,
    List<CandidateMatchCriterion> criteria,
    List<String> strengths,
    List<String> gaps
) {}
