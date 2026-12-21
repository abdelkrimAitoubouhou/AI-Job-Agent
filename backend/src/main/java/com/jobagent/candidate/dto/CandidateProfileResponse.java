package com.jobagent.candidate.dto;

import java.time.LocalDateTime;

public record CandidateProfileResponse(
    Long id,
    String firstName,
    String lastName,
    String email,
    String phone,
    String location,
    String portfolioUrl,
    String linkedinUrl,
    LocalDateTime createdAt,
    LocalDateTime updatedAt
) {}
