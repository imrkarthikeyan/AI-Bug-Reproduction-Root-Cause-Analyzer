package com.bugai.patch;

import com.bugai.bug.BugReport;
import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "patches")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PatchEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "bug_report_id", nullable = false)
    private BugReport bugReport;

    private String targetFile;
    private Integer startLine;
    private Integer endLine;

    @Column(columnDefinition = "TEXT", nullable = false)
    private String replacementCode;

    @Column(columnDefinition = "TEXT")
    private String explanation;

    private Double confidence;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    @PrePersist
    protected void onCreate() {
        createdAt = Instant.now();
    }
}
