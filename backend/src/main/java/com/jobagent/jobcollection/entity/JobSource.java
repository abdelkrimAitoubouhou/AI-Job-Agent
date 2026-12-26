package com.jobagent.jobcollection.entity;

import com.jobagent.job.entity.enums.JobType;
import com.jobagent.job.entity.enums.WorkMode;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.ColumnDefault;
import java.time.LocalDateTime;

@Entity
@Table(name = "job_sources", indexes = @Index(name = "idx_job_sources_active", columnList = "active"))
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class JobSource {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 150)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    @Builder.Default
    private JobSourceType type = JobSourceType.RSS;

    @Column(name = "source_url", nullable = false, length = 1000, unique = true)
    private String sourceUrl;

    @Column(length = 150)
    private String location;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "default_company_id")
    private com.jobagent.company.entity.Company defaultCompany;

    @Enumerated(EnumType.STRING)
    @Column(name = "default_job_type", nullable = false, length = 30)
    @Builder.Default
    private JobType defaultJobType = JobType.CDI;

    @Enumerated(EnumType.STRING)
    @Column(name = "default_work_mode", nullable = false, length = 20)
    @Builder.Default
    private WorkMode defaultWorkMode = WorkMode.HYBRID;

    @Column(nullable = false)
    @Builder.Default
    private boolean active = true;

    @Column(name = "fetch_interval_minutes", nullable = false)
    @ColumnDefault("360")
    @Builder.Default
    private int fetchIntervalMinutes = 360;

    @Column(name = "next_item_offset", nullable = false)
    @ColumnDefault("0")
    @Builder.Default
    private int nextItemOffset = 0;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @PrePersist
    void onCreate() {
        LocalDateTime now = LocalDateTime.now();
        createdAt = now; updatedAt = now;
    }
    @PreUpdate
    void onUpdate() { updatedAt = LocalDateTime.now(); }
}
