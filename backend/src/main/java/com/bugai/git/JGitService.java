package com.bugai.git;

import lombok.extern.slf4j.Slf4j;
import org.eclipse.jgit.api.Git;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.File;
import java.io.IOException;
import java.nio.file.*;
import java.nio.file.attribute.BasicFileAttributes;

@Service
@Slf4j
public class JGitService {

    @Value("${app.demo-repo-path:./demo-repository}")
    private String demoRepoPath;

    public Path cloneRepository(String repoUrl, String branch, Path targetDirectory) throws IOException {
        Path normalizedTarget = targetDirectory.toAbsolutePath().normalize();
        Files.createDirectories(normalizedTarget);

        if (repoUrl != null && (repoUrl.equalsIgnoreCase("demo") || repoUrl.endsWith("demo-repository") || repoUrl.contains("demo-account-service"))) {
            log.info("Copying embedded demo repository from {} to {}", demoRepoPath, normalizedTarget);
            copyDirectory(Paths.get(demoRepoPath), normalizedTarget);
            return normalizedTarget;
        }

        boolean isRemoteUrl = repoUrl != null && (repoUrl.startsWith("http://") || repoUrl.startsWith("https://") || repoUrl.startsWith("git@") || repoUrl.startsWith("git://"));

        if (repoUrl != null && !isRemoteUrl) {
            Path localPath = null;
            if (repoUrl.startsWith("file:/") || repoUrl.startsWith("file:\\")) {
                try { localPath = Paths.get(java.net.URI.create(repoUrl)); } catch (Exception ignored) {}
            } else {
                try {
                    Path p = Paths.get(repoUrl);
                    if (Files.exists(p)) {
                        localPath = p;
                    }
                } catch (Exception ignored) {}
            }

            if (localPath != null && Files.exists(localPath)) {
                log.info("Copying local repository from {} to {}", localPath, normalizedTarget);
                copyDirectory(localPath, normalizedTarget);
                return normalizedTarget;
            }
        }

        log.info("Cloning Git repository {} (branch: {}) to {}", repoUrl, branch, normalizedTarget);
        try {
            org.eclipse.jgit.api.CloneCommand cloneCommand = Git.cloneRepository()
                    .setURI(repoUrl)
                    .setBranch(branch != null ? branch : "main")
                    .setDirectory(normalizedTarget.toFile());

            String githubToken = System.getenv("GITHUB_TOKEN");
            if (githubToken != null && !githubToken.isBlank()) {
                cloneCommand.setCredentialsProvider(new org.eclipse.jgit.transport.UsernamePasswordCredentialsProvider(githubToken, ""));
            }

            cloneCommand.call().close();
            log.info("Successfully cloned repository {} to {}", repoUrl, normalizedTarget);
            return normalizedTarget;
        } catch (Exception e) {
            log.error("Failed to clone repository {}: {}", repoUrl, e.getMessage(), e);
            if (e.getMessage() != null && e.getMessage().contains("Authentication is required")) {
                throw new IOException("Repository '" + repoUrl + "' is PRIVATE. Please use a public GitHub repository URL, set GITHUB_TOKEN in .env, or use the embedded demo repository.", e);
            }
            throw new IOException("Failed to clone git repository: " + e.getMessage(), e);
        }
    }

    public void copyDirectory(Path source, Path target) throws IOException {
        Files.walkFileTree(source, new SimpleFileVisitor<>() {
            @Override
            public FileVisitResult preVisitDirectory(Path dir, BasicFileAttributes attrs) throws IOException {
                Path targetDir = target.resolve(source.relativize(dir));
                Files.createDirectories(targetDir);
                return FileVisitResult.CONTINUE;
            }

            @Override
            public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) throws IOException {
                Files.copy(file, target.resolve(source.relativize(file)), StandardCopyOption.REPLACE_EXISTING);
                return FileVisitResult.CONTINUE;
            }
        });
    }
}
