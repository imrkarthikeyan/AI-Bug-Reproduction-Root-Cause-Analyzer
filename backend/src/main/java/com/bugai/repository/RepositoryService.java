package com.bugai.repository;

import com.bugai.auth.User;
import com.bugai.auth.UserRepository;
import com.bugai.git.JGitService;
import com.bugai.repository.dto.RepositoryDto;
import com.bugai.repository.dto.RepositoryRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@Slf4j
@RequiredArgsConstructor
public class RepositoryService {

    private final RepositoryEntityRepository repositoryRepository;
    private final UserRepository userRepository;
    private final JGitService jGitService;

    @Value("${app.sandbox.workspace-dir:./sandbox-workspaces}")
    private String workspaceDir;

    @Transactional
    public RepositoryDto createRepository(RepositoryRequest request, String userEmail) {
        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new IllegalArgumentException("User not found: " + userEmail));

        String branch = (request.getBranch() == null || request.getBranch().isBlank()) ? "main" : request.getBranch();

        RepositoryEntity entity = RepositoryEntity.builder()
                .name(request.getName())
                .url(request.getUrl())
                .branch(branch)
                .isDemo(request.isDemo())
                .user(user)
                .build();

        RepositoryEntity saved = repositoryRepository.save(entity);

        Path repoLocalPath = Paths.get(workspaceDir, "repos", saved.getId().toString());
        try {
            jGitService.cloneRepository(saved.getUrl(), saved.getBranch(), repoLocalPath);
            saved.setLocalPath(repoLocalPath.toAbsolutePath().toString());
            repositoryRepository.save(saved);
        } catch (Exception e) {
            log.error("Failed to clone repository during creation: {}", e.getMessage());
            saved.setLocalPath(repoLocalPath.toAbsolutePath().toString());
        }

        return mapToDto(saved);
    }

    public List<RepositoryDto> getUserRepositories(String userEmail) {
        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new IllegalArgumentException("User not found: " + userEmail));
        return repositoryRepository.findByUser(user).stream()
                .map(this::mapToDto)
                .collect(Collectors.toList());
    }

    public RepositoryDto getRepositoryById(UUID id, String userEmail) {
        RepositoryEntity entity = repositoryRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Repository not found with ID: " + id));

        return mapToDto(entity);
    }

    public RepositoryDto createDemoRepositoryIfNotExist(String userEmail) {
        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new IllegalArgumentException("User not found: " + userEmail));

        List<RepositoryEntity> demos = repositoryRepository.findByIsDemoTrue();
        if (!demos.isEmpty()) {
            return mapToDto(demos.get(0));
        }

        RepositoryRequest request = RepositoryRequest.builder()
                .name("Demo Account Service")
                .url("demo")
                .branch("main")
                .isDemo(true)
                .build();

        return createRepository(request, userEmail);
    }

    private RepositoryDto mapToDto(RepositoryEntity entity) {
        return RepositoryDto.builder()
                .id(entity.getId())
                .name(entity.getName())
                .url(entity.getUrl())
                .branch(entity.getBranch())
                .isDemo(entity.isDemo())
                .localPath(entity.getLocalPath())
                .createdAt(entity.getCreatedAt())
                .build();
    }
}
