package com.jobagent.jobcollection.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(
        name = "job_fetch_history",
        indexes = @Index(
                name = "idx_fetch_history_source_date",
                columnList = "job_source_id, started_at"
        )
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class JobFetchHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "job_source_id", nullable = false)
    private JobSource jobSource;

    @Column(name = "started_at", nullable = false)
    private LocalDateTime startedAt;

    @Column(name = "finished_at")
    private LocalDateTime finishedAt;

    @Column(name = "fetched_count", nullable = false)
    private int fetchedCount;

    @Column(name = "created_count", nullable = false)
    private int createdCount;

    @Column(name = "updated_count", nullable = false)
    @Builder.Default
    private int updatedCount = 0;

    @Column(name = "duplicate_count", nullable = false)
    private int duplicateCount;

    @Column(name = "failed_count", nullable = false)
    private int failedCount;

    @Column(length = 30)
    private String status;

    @Column(name = "error_message", length = 2000)
    private String errorMessage;
}
