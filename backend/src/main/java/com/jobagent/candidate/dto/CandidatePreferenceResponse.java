package com.jobagent.candidate.dto;

import com.jobagent.candidate.entity.enums.ContractType;

import java.math.BigDecimal;
import java.util.List;

public record CandidatePreferenceResponse(
    Long id,
    Long candidateId,
    List<String> jobTitles,
    List<String> preferredCities,
    List<ContractType> contractTypes,
    Boolean remotePreference,
    Integer minimumMatchScore,
    BigDecimal minimumSalary,
    String salaryCurrency
) {}
