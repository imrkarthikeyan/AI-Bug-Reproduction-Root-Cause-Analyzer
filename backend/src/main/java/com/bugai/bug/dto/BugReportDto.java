package com.bugai.bug.dto;

import com.bugai.bug.BugStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BugReportDto {
    private UUID id;
    private UUID repositoryId;
    private String repositoryName;
    private String title;
    private String description;
    private String expectedBehavior;
    private String actualBehavior;
    private String stackTrace;
    private String environment;
    private BugStatus status;
    private Instant createdAt;
    private Instant updatedAt;
}
