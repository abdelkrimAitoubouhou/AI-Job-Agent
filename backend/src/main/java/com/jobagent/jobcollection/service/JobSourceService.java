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
        if (sourceRepository.existsBySourceUrl(r.sourceUrl().trim()))
            throw new IllegalArgumentException("A job source with this URL already exists.");
        return JobSourceResponse.from(sourceRepository.save(toEntity(new JobSource(), r)));
    }
    public JobSourceResponse update(Long id, JobSourceRequest r) {
        JobSource s = find(id);
        if (!s.getSourceUrl().equals(r.sourceUrl().trim()) && sourceRepository.existsBySourceUrl(r.sourceUrl().trim()))
            throw new IllegalArgumentException("A job source with this URL already exists.");
        return JobSourceResponse.from(sourceRepository.save(toEntity(s, r)));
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
        s.setActive(r.active()==null || r.active());
        if (r.defaultCompanyId()!=null) s.setDefaultCompany(companyRepository.findById(r.defaultCompanyId())
            .orElseThrow(() -> new ResourceNotFoundException("Company not found: "+r.defaultCompanyId())));
        else s.setDefaultCompany(null);
        return s;
    }
    private JobSource find(Long id) { return sourceRepository.findById(id)
        .orElseThrow(() -> new ResourceNotFoundException("Job source not found: "+id)); }
}
