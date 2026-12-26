package com.jobagent.jobcollection.service;

import com.jobagent.common.exception.ResourceNotFoundException;
import com.jobagent.company.entity.Company;
import com.jobagent.company.repository.CompanyRepository;
import com.jobagent.jobcollection.dto.*;
import com.jobagent.jobcollection.entity.*;
import com.jobagent.jobcollection.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

@Service @RequiredArgsConstructor @Transactional
public class JobSourceService {
    private final JobSourceRepository sourceRepository;
    private final CompanyRepository companyRepository;

    public JobSourceResponse create(JobSourceRequest r) {
        String sourceUrl = JobUrlNormalizer.normalize(r.sourceUrl());
        if (sourceRepository.existsBySourceUrl(sourceUrl))
            throw new IllegalArgumentException("A job source with this URL already exists.");
        JobSource source = toEntity(new JobSource(), r);
        source.setSourceUrl(sourceUrl);
        return JobSourceResponse.from(sourceRepository.save(source));
    }
    public JobSourceResponse update(Long id, JobSourceRequest r) {
        JobSource s = find(id);
        String sourceUrl = JobUrlNormalizer.normalize(r.sourceUrl());
        if (!s.getSourceUrl().equals(sourceUrl) && sourceRepository.existsBySourceUrl(sourceUrl))
            throw new IllegalArgumentException("A job source with this URL already exists.");
        JobSource source = toEntity(s, r);
        source.setSourceUrl(sourceUrl);
        return JobSourceResponse.from(sourceRepository.save(source));
    }
    @Transactional(readOnly=true)
    public List<JobSourceResponse> getAll() { return sourceRepository.findAll().stream().map(JobSourceResponse::from).toList(); }
    @Transactional(readOnly=true)
    public JobSourceResponse get(Long id) { return JobSourceResponse.from(find(id)); }
    public void delete(Long id) { sourceRepository.delete(find(id)); }
    private JobSource toEntity(JobSource s, JobSourceRequest r) {
        s.setName(r.name().trim()); s.setType(r.type()); s.setSourceUrl(r.sourceUrl().trim());
        s.setLocation(r.location()==null?null:r.location().trim());
        s.setDefaultJobType(r.defaultJobType()); s.setDefaultWorkMode(r.defaultWorkMode());
        if (r.fetchIntervalMinutes() != null) s.setFetchIntervalMinutes(r.fetchIntervalMinutes());
        s.setActive(r.active()==null || r.active());
        if (r.defaultCompanyId()!=null) s.setDefaultCompany(companyRepository.findById(r.defaultCompanyId())
            .orElseThrow(() -> new ResourceNotFoundException("Company not found: "+r.defaultCompanyId())));
        else s.setDefaultCompany(null);
        return s;
    }
    private JobSource find(Long id) { return sourceRepository.findById(id)
        .orElseThrow(() -> new ResourceNotFoundException("Job source not found: "+id)); }
}
