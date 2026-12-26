package com.jobagent.candidate.entity;

import com.jobagent.candidate.entity.enums.ContractType;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "candidate_preferences")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CandidatePreference {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "candidate_id", nullable = false, unique = true)
    private CandidateProfile candidate;

    @ElementCollection
    @CollectionTable(
        name = "candidate_job_titles",
        joinColumns = @JoinColumn(name = "preference_id")
    )
    @Column(name = "job_title", nullable = false)
    @Builder.Default
    private List<String> jobTitles = new ArrayList<>();

    @ElementCollection
    @CollectionTable(
        name = "candidate_preferred_cities",
        joinColumns = @JoinColumn(name = "preference_id")
    )
    @Column(name = "city", nullable = false)
    @Builder.Default
    private List<String> preferredCities = new ArrayList<>();

    @ElementCollection(targetClass = ContractType.class)
    @CollectionTable(
        name = "candidate_contract_types",
        joinColumns = @JoinColumn(name = "preference_id")
    )
    @Enumerated(EnumType.STRING)
    @Column(name = "contract_type", nullable = false)
    @Builder.Default
    private List<ContractType> contractTypes = new ArrayList<>();

    @Builder.Default
    @Column(nullable = false)
    private Boolean remotePreference = false;

    @Builder.Default
    @Column(nullable = false)
    private Integer minimumMatchScore = 70;

    @Column(name = "minimum_salary", precision = 12, scale = 2)
    private BigDecimal minimumSalary;

    @Column(name = "salary_currency", length = 3)
    private String salaryCurrency;
}
