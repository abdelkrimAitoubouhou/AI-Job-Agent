package com.jobagent.jobcollection.dto;
import com.jobagent.jobcollection.entity.JobSource;
import com.jobagent.jobcollection.entity.JobSourceType;
import com.jobagent.job.entity.enums.JobType;
import com.jobagent.job.entity.enums.WorkMode;
import java.time.LocalDateTime;
public record JobSourceResponse(Long id, String name, JobSourceType type, String sourceUrl,
    String location, Long defaultCompanyId, String defaultCompanyName, JobType defaultJobType,
    WorkMode defaultWorkMode, boolean active, int fetchIntervalMinutes,
    LocalDateTime createdAt, LocalDateTime updatedAt) {
    public static JobSourceResponse from(JobSource s) {
        return new JobSourceResponse(s.getId(), s.getName(), s.getType(), s.getSourceUrl(),
            s.getLocation(), s.getDefaultCompany()==null?null:s.getDefaultCompany().getId(),
            s.getDefaultCompany()==null?null:s.getDefaultCompany().getName(),
            s.getDefaultJobType(), s.getDefaultWorkMode(), s.isActive(), s.getFetchIntervalMinutes(),
            s.getCreatedAt(), s.getUpdatedAt());
    }
}
