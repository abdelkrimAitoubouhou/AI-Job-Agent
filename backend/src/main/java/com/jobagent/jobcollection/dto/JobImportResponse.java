package com.jobagent.jobcollection.dto;

import com.jobagent.job.dto.JobResponse;

public record JobImportResponse(JobResponse job, boolean created) {}
