package com.bugai.codeanalysis.detection;

import com.bugai.codeanalysis.model.LanguageType;
import com.bugai.codeanalysis.model.ProjectProfile;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Service
@Slf4j
public class ProjectDetectionService {

    public ProjectProfile detectProject(Path workspaceRoot) {
        Path normalizedWorkspace = workspaceRoot.toAbsolutePath().normalize();
        log.info("=== Automatic Multi-Language Project Detection ===");
        log.info("Workspace Root: {}", normalizedWorkspace);

        Map<LanguageType, Long> counts = countLanguageFiles(normalizedWorkspace);
        Set<LanguageType> detectedLangs = counts.entrySet().stream()
                .filter(e -> e.getValue() > 0)
                .map(Map.Entry::getKey)
                .collect(Collectors.toSet());

        List<String> buildFiles = findBuildFiles(normalizedWorkspace);

        // Detect Sub-projects / Monorepos
        Path projectRoot = selectProjectRoot(normalizedWorkspace, detectedLangs, buildFiles);
        LanguageType primaryLang = determinePrimaryLanguage(counts, buildFiles, projectRoot);

        String framework = detectFramework(normalizedWorkspace, primaryLang, buildFiles);
        String buildSystem = detectBuildSystem(normalizedWorkspace, primaryLang, buildFiles);
        String testFramework = detectTestFramework(normalizedWorkspace, primaryLang, buildFiles);
        String packageManager = detectPackageManager(normalizedWorkspace, primaryLang, buildFiles);
        String dockerImage = determineDockerImage(primaryLang);

        List<String> sourceRoots = detectSourceRoots(normalizedWorkspace, primaryLang);
        List<String> testRoots = detectTestRoots(normalizedWorkspace, primaryLang);

        double confidence = calculateConfidence(primaryLang, detectedLangs, buildFiles, counts);

        ProjectProfile profile = ProjectProfile.builder()
                .repositoryRoot(normalizedWorkspace)
                .projectRoot(projectRoot)
                .primaryLanguage(primaryLang)
                .detectedLanguages(detectedLangs)
                .framework(framework)
                .buildSystem(buildSystem)
                .testFramework(testFramework)
                .packageManager(packageManager)
                .sourceRoots(sourceRoots)
                .testRoots(testRoots)
                .buildFiles(buildFiles)
                .languageFileCounts(counts)
                .dockerImage(dockerImage)
                .confidence(confidence)
                .build();

        log.info("Detected Primary Language: {} (Confidence: {})", primaryLang, String.format("%.2f", confidence));
        log.info("Detected All Languages: {}", detectedLangs);
        log.info("Detected Framework: {}, BuildSystem: {}, TestFramework: {}", framework, buildSystem, testFramework);
        log.info("Selected Project Root: {}", projectRoot);

        return profile;
    }

    private Map<LanguageType, Long> countLanguageFiles(Path workspaceRoot) {
        Map<LanguageType, Long> counts = new EnumMap<>(LanguageType.class);
        for (LanguageType lang : LanguageType.values()) {
            counts.put(lang, 0L);
        }

        if (!Files.exists(workspaceRoot) || !Files.isDirectory(workspaceRoot)) {
            return counts;
        }

        try (Stream<Path> stream = Files.walk(workspaceRoot)) {
            stream.filter(Files::isRegularFile)
                    .filter(p -> !isIgnoredDirectory(p))
                    .forEach(p -> {
                        String name = p.getFileName().toString().toLowerCase();
                        if (name.endsWith(".java")) {
                            counts.put(LanguageType.JAVA, counts.get(LanguageType.JAVA) + 1);
                        } else if (name.endsWith(".py")) {
                            counts.put(LanguageType.PYTHON, counts.get(LanguageType.PYTHON) + 1);
                        } else if (name.endsWith(".ts") || name.endsWith(".tsx")) {
                            counts.put(LanguageType.TYPESCRIPT, counts.get(LanguageType.TYPESCRIPT) + 1);
                        } else if (name.endsWith(".js") || name.endsWith(".jsx")) {
                            counts.put(LanguageType.JAVASCRIPT, counts.get(LanguageType.JAVASCRIPT) + 1);
                        } else if (name.endsWith(".go")) {
                            counts.put(LanguageType.GO, counts.get(LanguageType.GO) + 1);
                        }
                    });
        } catch (IOException e) {
            log.warn("Error walking workspace directory during detection: {}", e.getMessage());
        }
        return counts;
    }

    private List<String> findBuildFiles(Path workspaceRoot) {
        List<String> buildFiles = new ArrayList<>();
        if (!Files.exists(workspaceRoot)) return buildFiles;

        try (Stream<Path> stream = Files.walk(workspaceRoot)) {
            stream.filter(Files::isRegularFile)
                    .filter(p -> !isIgnoredDirectory(p))
                    .forEach(p -> {
                        String fname = p.getFileName().toString().toLowerCase();
                        if (fname.equals("pom.xml") || fname.equals("build.gradle") || fname.equals("build.gradle.kts")
                                || fname.equals("requirements.txt") || fname.equals("pyproject.toml") || fname.equals("setup.py") || fname.equals("pipfile")
                                || fname.equals("package.json") || fname.equals("tsconfig.json") || fname.equals("go.mod")) {
                            buildFiles.add(workspaceRoot.relativize(p).toString().replace('\\', '/'));
                        }
                    });
        } catch (IOException ignored) {}
        return buildFiles;
    }

    private Path selectProjectRoot(Path workspaceRoot, Set<LanguageType> detectedLangs, List<String> buildFiles) {
        if (detectedLangs.contains(LanguageType.JAVA)) {
            // Check if there is a specific subfolder containing pom.xml or src/main/java
            for (String bfile : buildFiles) {
                if (bfile.endsWith("pom.xml") || bfile.endsWith("build.gradle")) {
                    Path candidate = workspaceRoot.resolve(bfile).getParent();
                    if (candidate != null && Files.exists(candidate.resolve("src/main/java"))) {
                        return candidate;
                    }
                }
            }
        }
        // For multi-language repos (e.g. backend/ Python + frontend/ JS), workspace root remains workspaceRoot
        return workspaceRoot;
    }

    private LanguageType determinePrimaryLanguage(Map<LanguageType, Long> counts, List<String> buildFiles, Path projectRoot) {
        // Priority 1: Check build manifest files at or near root
        for (String bf : buildFiles) {
            if (bf.equals("pom.xml") || bf.endsWith("/pom.xml") || bf.contains("build.gradle")) return LanguageType.JAVA;
            if (bf.equals("go.mod") || bf.endsWith("/go.mod")) return LanguageType.GO;
            if (bf.equals("requirements.txt") || bf.equals("pyproject.toml") || bf.contains("/requirements.txt")) return LanguageType.PYTHON;
        }

        // Priority 2: File count comparison
        LanguageType maxLang = LanguageType.UNKNOWN;
        long maxCount = 0;
        for (Map.Entry<LanguageType, Long> entry : counts.entrySet()) {
            if (entry.getKey() != LanguageType.UNKNOWN && entry.getValue() > maxCount) {
                maxCount = entry.getValue();
                maxLang = entry.getKey();
            }
        }
        return maxLang;
    }

    private String detectFramework(Path workspaceRoot, LanguageType primaryLang, List<String> buildFiles) {
        if (primaryLang == LanguageType.JAVA) {
            return "Spring Boot";
        } else if (primaryLang == LanguageType.PYTHON) {
            String content = readBuildFilesContent(workspaceRoot, buildFiles);
            if (content.contains("fastapi")) return "FastAPI";
            if (content.contains("flask")) return "Flask";
            if (content.contains("django")) return "Django";
            return "Python App";
        } else if (primaryLang == LanguageType.JAVASCRIPT || primaryLang == LanguageType.TYPESCRIPT) {
            String content = readBuildFilesContent(workspaceRoot, buildFiles);
            if (content.contains("react")) return "React";
            if (content.contains("next")) return "Next.js";
            if (content.contains("express")) return "Express";
            if (content.contains("@nestjs")) return "NestJS";
            return "Node App";
        } else if (primaryLang == LanguageType.GO) {
            String content = readBuildFilesContent(workspaceRoot, buildFiles);
            if (content.contains("gin-gonic")) return "Gin";
            if (content.contains("gofiber")) return "Fiber";
            return "Go App";
        }
        return "Generic";
    }

    private String detectBuildSystem(Path workspaceRoot, LanguageType primaryLang, List<String> buildFiles) {
        if (primaryLang == LanguageType.JAVA) {
            return buildFiles.stream().anyMatch(f -> f.contains("gradle")) ? "Gradle" : "Maven";
        } else if (primaryLang == LanguageType.PYTHON) {
            return "pip";
        } else if (primaryLang == LanguageType.JAVASCRIPT || primaryLang == LanguageType.TYPESCRIPT) {
            return "npm";
        } else if (primaryLang == LanguageType.GO) {
            return "Go Modules";
        }
        return "Unknown";
    }

    private String detectTestFramework(Path workspaceRoot, LanguageType primaryLang, List<String> buildFiles) {
        if (primaryLang == LanguageType.JAVA) return "JUnit 5";
        if (primaryLang == LanguageType.PYTHON) return "pytest";
        if (primaryLang == LanguageType.JAVASCRIPT || primaryLang == LanguageType.TYPESCRIPT) {
            String content = readBuildFilesContent(workspaceRoot, buildFiles);
            return content.contains("vitest") ? "Vitest" : "Jest";
        }
        if (primaryLang == LanguageType.GO) return "go test";
        return "Unknown";
    }

    private String detectPackageManager(Path workspaceRoot, LanguageType primaryLang, List<String> buildFiles) {
        if (primaryLang == LanguageType.JAVA) return "Maven";
        if (primaryLang == LanguageType.PYTHON) return "pip";
        if (primaryLang == LanguageType.JAVASCRIPT || primaryLang == LanguageType.TYPESCRIPT) return "npm";
        if (primaryLang == LanguageType.GO) return "go mod";
        return "Unknown";
    }

    private String determineDockerImage(LanguageType primaryLang) {
        return switch (primaryLang) {
            case JAVA -> "maven:3.9-eclipse-temurin-21";
            case PYTHON -> "python:3.12";
            case JAVASCRIPT, TYPESCRIPT -> "node:22";
            case GO -> "golang:1.24";
            default -> "ubuntu:24.04";
        };
    }

    private List<String> detectSourceRoots(Path workspaceRoot, LanguageType primaryLang) {
        List<String> roots = new ArrayList<>();
        if (primaryLang == LanguageType.JAVA) {
            roots.add("src/main/java");
        } else if (primaryLang == LanguageType.PYTHON) {
            if (Files.exists(workspaceRoot.resolve("backend/app"))) roots.add("backend/app");
            else if (Files.exists(workspaceRoot.resolve("app"))) roots.add("app");
            else roots.add(".");
        } else if (primaryLang == LanguageType.JAVASCRIPT || primaryLang == LanguageType.TYPESCRIPT) {
            if (Files.exists(workspaceRoot.resolve("frontend/src"))) roots.add("frontend/src");
            else if (Files.exists(workspaceRoot.resolve("src"))) roots.add("src");
            else roots.add(".");
        } else {
            roots.add(".");
        }
        return roots;
    }

    private List<String> detectTestRoots(Path workspaceRoot, LanguageType primaryLang) {
        List<String> roots = new ArrayList<>();
        if (primaryLang == LanguageType.JAVA) {
            roots.add("src/test/java");
        } else if (primaryLang == LanguageType.PYTHON) {
            if (Files.exists(workspaceRoot.resolve("tests"))) roots.add("tests");
            else if (Files.exists(workspaceRoot.resolve("backend/tests"))) roots.add("backend/tests");
            else roots.add(".");
        } else {
            roots.add("tests");
        }
        return roots;
    }

    private double calculateConfidence(LanguageType primaryLang, Set<LanguageType> detectedLangs, List<String> buildFiles, Map<LanguageType, Long> counts) {
        if (primaryLang == LanguageType.UNKNOWN || counts.getOrDefault(primaryLang, 0L) == 0) {
            return 0.0;
        }
        if (!buildFiles.isEmpty()) {
            return 0.95;
        }
        return 0.80;
    }

    private String readBuildFilesContent(Path workspaceRoot, List<String> buildFiles) {
        StringBuilder sb = new StringBuilder();
        for (String bf : buildFiles) {
            try {
                Path p = workspaceRoot.resolve(bf);
                if (Files.exists(p)) {
                    sb.append(Files.readString(p).toLowerCase()).append("\n");
                }
            } catch (Exception ignored) {}
        }
        return sb.toString();
    }

    private boolean isIgnoredDirectory(Path p) {
        for (Path segment : p) {
            String name = segment.toString().toLowerCase();
            if (name.equals(".git") || name.equals("node_modules") || name.equals("__pycache__") || name.equals(".venv")) {
                return true;
            }
        }
        return false;
    }
}
