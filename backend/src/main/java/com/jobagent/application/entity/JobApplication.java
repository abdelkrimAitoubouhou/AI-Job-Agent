package com.jobagent.application.entity;

import com.jobagent.candidate.entity.CandidateProfile;
import com.jobagent.job.entity.Job;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(
    name = "job_applications",
    uniqueConstraints = @UniqueConstraint(
        name = "uk_job_application_candidate_job",
        columnNames = {"candidate_id", "job_id"}
    ),
    indexes = {
        @Index(name = "idx_job_applications_candidate_status", columnList = "candidate_id,status"),
        @Index(name = "idx_job_applications_reminder", columnList = "reminder_at")
    }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class JobApplication {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "candidate_id", nullable = false)
    private CandidateProfile candidate;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "job_id", nullable = false)
    private Job job;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "draft_id")
    private ApplicationDraft draft;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    @Builder.Default
    private JobApplicationStatus status = JobApplicationStatus.SAVED;

    @Column(columnDefinition = "TEXT")
    private String notes;

    @Column(name = "next_action", length = 500)
    private String nextAction;

    @Column(name = "reminder_at")
    private LocalDateTime reminderAt;

    @Column(name = "submitted_at")
    private LocalDateTime submittedAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        LocalDateTime now = LocalDateTime.now();
        createdAt = now;
        updatedAt = now;
        if (status == null) status = JobApplicationStatus.SAVED;
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }
}
