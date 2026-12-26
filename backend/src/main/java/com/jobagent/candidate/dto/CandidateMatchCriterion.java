package com.jobagent.candidate.dto;

public record CandidateMatchCriterion(
    String key,
    String label,
    double points,
    double weight,
    String status,
    String explanation
) {}
