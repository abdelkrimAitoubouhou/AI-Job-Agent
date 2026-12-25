
package com.jobagent.company.dto;

import com.jobagent.company.entity.Company;

import java.time.LocalDateTime;

public record CompanyResponse(
        Long id,
        String name,
        String website,
        String description,
        String industry,
        String location,
        String logoUrl,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {

    public static CompanyResponse from(Company company) {
        return new CompanyResponse(
                company.getId(),
                company.getName(),
                company.getWebsite(),
                company.getDescription(),
                company.getIndustry(),
                company.getLocation(),
                company.getLogoUrl(),
                company.getCreatedAt(),
                company.getUpdatedAt()
        );
    }
}
