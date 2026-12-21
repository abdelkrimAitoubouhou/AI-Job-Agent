package com.jobagent.candidate.entity;

import com.jobagent.candidate.entity.enums.ProficiencyLevel;
import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(
    name = "candidate_skills",
    uniqueConstraints = @UniqueConstraint(
        name = "uk_candidate_skill",
        columnNames = {"candidate_id", "name"}
    )
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CandidateSkill {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "candidate_id", nullable = false)
    private CandidateProfile candidate;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(length = 50)
    private String category;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ProficiencyLevel proficiencyLevel;

    @Column(nullable = false)
    private Integer yearsOfExperience;

    @Builder.Default
    @Column(nullable = false)
    private Boolean verifiedByCandidate = false;
}
