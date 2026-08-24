package com.bugai.repository.dto;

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
public class RepositoryDto {
    private UUID id;
    private String name;
    private String url;
    private String branch;
    private boolean isDemo;
    private String localPath;
    private Instant createdAt;
}
