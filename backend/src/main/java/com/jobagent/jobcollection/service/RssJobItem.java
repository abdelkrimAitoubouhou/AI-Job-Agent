package com.jobagent.jobcollection.service;

import com.jobagent.job.entity.enums.JobType;

import java.time.LocalDateTime;
import java.util.List;

public record RssJobItem(
        String title,
        String description,
        String link,
        String companyName,
        LocalDateTime publishedAt,
        List<String> skills,
        JobType jobType
) {}
