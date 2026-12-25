
package com.jobagent.company.service;

import com.jobagent.company.dto.CompanyRequest;
import com.jobagent.company.dto.CompanyResponse;
import com.jobagent.company.entity.Company;
import com.jobagent.company.repository.CompanyRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class CompanyService {

    private final CompanyRepository companyRepository;

    public CompanyResponse create(CompanyRequest request) {
        if (companyRepository.existsByNameIgnoreCase(request.name().trim())) {
            throw new IllegalArgumentException("A company with this name already exists.");
        }

        Company company = Company.builder()
                .name(request.name().trim())
                .website(request.website())
                .description(request.description())
                .industry(request.industry())
                .location(request.location())
                .logoUrl(request.logoUrl())
                .build();

        return CompanyResponse.from(companyRepository.save(company));
    }

    @Transactional(readOnly = true)
    public List<CompanyResponse> getAll() {
        return companyRepository.findAll()
                .stream()
                .map(CompanyResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public CompanyResponse getById(Long id) {
        return CompanyResponse.from(findCompany(id));
    }

    public CompanyResponse update(Long id, CompanyRequest request) {
        Company company = findCompany(id);

        companyRepository.findByNameIgnoreCase(request.name().trim())
                .filter(existing -> !existing.getId().equals(id))
                .ifPresent(existing -> {
                    throw new IllegalArgumentException(
                            "A company with this name already exists."
                    );
                });

        company.setName(request.name().trim());
        company.setWebsite(request.website());
        company.setDescription(request.description());
        company.setIndustry(request.industry());
        company.setLocation(request.location());
        company.setLogoUrl(request.logoUrl());

        return CompanyResponse.from(companyRepository.save(company));
    }

    public void delete(Long id) {
        Company company = findCompany(id);
        companyRepository.delete(company);
    }

    private Company findCompany(Long id) {
        return companyRepository.findById(id)
                .orElseThrow(() ->
                        new IllegalArgumentException("Company not found: " + id)
                );
    }


    @Transactional(readOnly = true)
    public Page<CompanyResponse> search(
            String q,
            String industry,
            String location,
            int page,
            int size,
            String sortBy,
            String direction
    ) {
        if (page < 0) {
            throw new IllegalArgumentException("Page must be greater than or equal to 0.");
        }

        if (size < 1 || size > 100) {
            throw new IllegalArgumentException("Page size must be between 1 and 100.");
        }

        if (!List.of("name", "industry", "location", "createdAt")
                .contains(sortBy)) {
            throw new IllegalArgumentException("Invalid sort field.");
        }

        Sort.Direction sortDirection =
                "desc".equalsIgnoreCase(direction)
                        ? Sort.Direction.DESC
                        : Sort.Direction.ASC;

        Pageable pageable = PageRequest.of(
                page,
                size,
                Sort.by(sortDirection, sortBy)
        );

        Page<Company> companies = companyRepository.search(
                normalize(q),
                normalize(industry),
                normalize(location),
                pageable
        );

        return companies.map(CompanyResponse::from);
    }

    private String normalize(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

}
