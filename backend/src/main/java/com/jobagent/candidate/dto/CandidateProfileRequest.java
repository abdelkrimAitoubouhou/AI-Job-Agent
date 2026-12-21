package com.jobagent.candidate.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CandidateProfileRequest(
    @NotBlank @Size(max = 100) String firstName,
    @NotBlank @Size(max = 100) String lastName,
    @NotBlank @Email @Size(max = 180) String email,
    @Size(max = 30) String phone,
    @Size(max = 100) String location,
    @Size(max = 255) String portfolioUrl,
    @Size(max = 255) String linkedinUrl
) {}
