package com.bugai.analysis;

import com.bugai.bug.BugReport;
import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "analysis_jobs")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AnalysisJob {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @com.fasterxml.jackson.annotation.JsonIgnore
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "bug_report_id", nullable = false)
    private BugReport bugReport;

    @Column(nullable = false)
    private String status; // QUEUED, RUNNING, COMPLETED, FAILED

    private String currentStage;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "job_logs", joinColumns = @JoinColumn(name = "job_id"))
    @Column(name = "log_line", columnDefinition = "TEXT")
    @Builder.Default
    private List<String> logs = new ArrayList<>();

    @Column(columnDefinition = "TEXT")
    private String errorMessage;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    private Instant updatedAt;

    @PrePersist
    protected void onCreate() {
        createdAt = Instant.now();
        updatedAt = Instant.now();
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = Instant.now();
    }
}
