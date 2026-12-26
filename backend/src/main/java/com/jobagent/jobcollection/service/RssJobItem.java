package com.jobagent.jobcollection.service;

import com.jobagent.job.entity.enums.JobType;
import com.jobagent.job.entity.enums.WorkMode;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public record RssJobItem(
        String title,
        String description,
        String link,
        String companyName,
        LocalDateTime publishedAt,
        List<String> skills,
        JobType jobType,
        WorkMode workMode,
        String location,
        BigDecimal salaryMin,
        BigDecimal salaryMax,
        String salaryCurrency,
        LocalDate expiresAt
) {
    public RssJobItem(
        String title,
        String description,
        String link,
        String companyName,
        LocalDateTime publishedAt,
        List<String> skills,
        JobType jobType
    ) {
        this(title, description, link, companyName, publishedAt, skills, jobType,
            null, null, null, null, null, null);
    }
}
