package com.jobagent.candidate.dto;

import com.jobagent.candidate.entity.enums.ContractType;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.util.List;

public record CandidatePreferenceRequest(
    @NotEmpty List<@NotBlank @Size(max = 100) String> jobTitles,
    @NotEmpty List<@NotBlank @Size(max = 100) String> preferredCities,
    @NotEmpty List<@NotNull ContractType> contractTypes,
    Boolean remotePreference,
    @NotNull @Min(0) @Max(100) Integer minimumMatchScore,
    @DecimalMin(value = "0.0", inclusive = true) @Digits(integer = 10, fraction = 2)
    BigDecimal minimumSalary,
    @Pattern(regexp = "^[A-Z]{3}$", message = "Currency must be a 3-letter ISO code")
    String salaryCurrency
) {}
