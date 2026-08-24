package com.bugai.repository;

import com.bugai.repository.dto.RepositoryDto;
import com.bugai.repository.dto.RepositoryRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/repositories")
@RequiredArgsConstructor
public class RepositoryController {

    private final RepositoryService repositoryService;

    @PostMapping
    public ResponseEntity<RepositoryDto> createRepository(
            @Valid @RequestBody RepositoryRequest request,
            @AuthenticationPrincipal UserDetails userDetails) {
        return ResponseEntity.ok(repositoryService.createRepository(request, userDetails.getUsername()));
    }

    @PostMapping("/demo")
    public ResponseEntity<RepositoryDto> createDemoRepository(
            @AuthenticationPrincipal UserDetails userDetails) {
        return ResponseEntity.ok(repositoryService.createDemoRepositoryIfNotExist(userDetails.getUsername()));
    }

    @GetMapping
    public ResponseEntity<List<RepositoryDto>> getUserRepositories(
            @AuthenticationPrincipal UserDetails userDetails) {
        return ResponseEntity.ok(repositoryService.getUserRepositories(userDetails.getUsername()));
    }

    @GetMapping("/{id}")
    public ResponseEntity<RepositoryDto> getRepositoryById(
            @PathVariable UUID id,
            @AuthenticationPrincipal UserDetails userDetails) {
        return ResponseEntity.ok(repositoryService.getRepositoryById(id, userDetails.getUsername()));
    }
}
