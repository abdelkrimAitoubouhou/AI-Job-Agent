package com.jobagent.application.entity;

import com.jobagent.candidate.entity.CandidateProfile;
import com.jobagent.job.entity.Job;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(
    name = "application_drafts",
    uniqueConstraints = @UniqueConstraint(
        name = "uk_application_draft_candidate_job",
        columnNames = {"candidate_id", "job_id"}
    )
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ApplicationDraft {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "candidate_id", nullable = false)
    private CandidateProfile candidate;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "job_id", nullable = false)
    private Job job;

    @Column(name = "source_cv_id", nullable = false)
    private Long sourceCvId;

    @Column(name = "source_cv_filename", nullable = false, length = 255)
    private String sourceCvFilename;

    @Column(nullable = false, length = 2)
    private String language;

    @Column(name = "tailored_resume", nullable = false, columnDefinition = "TEXT")
    private String tailoredResume;

    @Column(name = "cover_letter", nullable = false, columnDefinition = "TEXT")
    private String coverLetter;

    @Column(name = "generated_at", nullable = false)
    private LocalDateTime generatedAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        LocalDateTime now = LocalDateTime.now();
        generatedAt = now;
        updatedAt = now;
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }
}
