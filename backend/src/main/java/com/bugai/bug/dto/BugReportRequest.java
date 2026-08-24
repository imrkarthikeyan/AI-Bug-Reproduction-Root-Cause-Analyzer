package com.bugai.bug.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BugReportRequest {

    @NotNull(message = "Repository ID is required")
    private UUID repositoryId;

    @NotBlank(message = "Title is required")
    private String title;

    private String description;
    private String expectedBehavior;
    private String actualBehavior;
    private String stackTrace;
    private String environment;
}
