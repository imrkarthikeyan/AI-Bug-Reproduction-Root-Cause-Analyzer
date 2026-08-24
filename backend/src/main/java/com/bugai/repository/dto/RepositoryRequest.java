package com.bugai.repository.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RepositoryRequest {

    @NotBlank(message = "Repository name is required")
    private String name;

    @NotBlank(message = "Repository URL is required")
    private String url;

    private String branch;

    private boolean isDemo;
}
