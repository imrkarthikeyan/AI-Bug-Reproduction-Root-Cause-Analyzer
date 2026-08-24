package com.bugai.codeanalysis;

import com.bugai.codeanalysis.dto.ClassInfo;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RepositoryIndex {

    private Path workspaceRoot;
    private Path projectRoot;
    private int discoveredJavaFilesCount;
    private int parsedCompilationUnitsCount;
    @Builder.Default
    private List<String> parseErrors = new ArrayList<>();
    @Builder.Default
    private List<ClassInfo> classes = new ArrayList<>();
    @Builder.Default
    private Map<String, String> fqcnToRelativePath = new HashMap<>();
    @Builder.Default
    private Map<String, String> classNameToRelativePath = new HashMap<>();
    @Builder.Default
    private Map<String, String> fileNameToRelativePath = new HashMap<>();
    @Builder.Default
    private Set<String> ambiguousNames = new HashSet<>();

    public Optional<Path> resolveFilePath(String rawPath) {
        if (rawPath == null || rawPath.isBlank()) {
            return Optional.empty();
        }

        String normalizedInput = rawPath.replace("\\", "/").trim();

        // 1. Path Traversal Check
        if (normalizedInput.contains("..")) {
            return Optional.empty();
        }

        // 2. Direct relative path lookup under projectRoot / workspaceRoot
        if (projectRoot != null) {
            Path directProjectFile = projectRoot.resolve(normalizedInput).normalize();
            if (isSafePathWithinWorkspace(directProjectFile) && Files.exists(directProjectFile) && Files.isRegularFile(directProjectFile)) {
                return Optional.of(directProjectFile);
            }
        }

        if (workspaceRoot != null) {
            Path directWorkspaceFile = workspaceRoot.resolve(normalizedInput).normalize();
            if (isSafePathWithinWorkspace(directWorkspaceFile) && Files.exists(directWorkspaceFile) && Files.isRegularFile(directWorkspaceFile)) {
                return Optional.of(directWorkspaceFile);
            }
        }

        // 3. Match Fully Qualified Class Name (FQCN)
        if (fqcnToRelativePath.containsKey(normalizedInput)) {
            return toAbsolutePath(fqcnToRelativePath.get(normalizedInput));
        }

        String withoutJavaExt = normalizedInput;
        if (withoutJavaExt.endsWith(".java")) {
            withoutJavaExt = withoutJavaExt.substring(0, withoutJavaExt.length() - 5);
        }

        if (fqcnToRelativePath.containsKey(withoutJavaExt)) {
            return toAbsolutePath(fqcnToRelativePath.get(withoutJavaExt));
        }

        // 4. Match simple Class Name (only if unambiguous)
        String simpleClassName = withoutJavaExt.contains(".")
                ? withoutJavaExt.substring(withoutJavaExt.lastIndexOf('.') + 1)
                : withoutJavaExt;

        if (!ambiguousNames.contains(simpleClassName) && classNameToRelativePath.containsKey(simpleClassName)) {
            return toAbsolutePath(classNameToRelativePath.get(simpleClassName));
        }

        // 5. Match File Name (only if unambiguous)
        String fileName = simpleClassName + ".java";
        if (!ambiguousNames.contains(fileName) && fileNameToRelativePath.containsKey(fileName)) {
            return toAbsolutePath(fileNameToRelativePath.get(fileName));
        }

        // 6. Try removing leading common source prefixes like src/main/java/ or src/test/java/
        String strippedPath = normalizedInput;
        if (strippedPath.startsWith("src/main/java/")) {
            strippedPath = strippedPath.substring("src/main/java/".length());
        } else if (strippedPath.startsWith("src/test/java/")) {
            strippedPath = strippedPath.substring("src/test/java/".length());
        }

        if (strippedPath.endsWith(".java")) {
            String fqcnCandidate = strippedPath.substring(0, strippedPath.length() - 5).replace('/', '.');
            if (fqcnToRelativePath.containsKey(fqcnCandidate)) {
                return toAbsolutePath(fqcnToRelativePath.get(fqcnCandidate));
            }
        }

        return Optional.empty();
    }

    private Optional<Path> toAbsolutePath(String relativePath) {
        if (relativePath == null) return Optional.empty();
        Path base = (projectRoot != null) ? projectRoot : workspaceRoot;
        if (base == null) return Optional.empty();

        Path resolved = base.resolve(relativePath).normalize();
        if (isSafePathWithinWorkspace(resolved) && Files.exists(resolved) && Files.isRegularFile(resolved)) {
            return Optional.of(resolved);
        }
        return Optional.empty();
    }

    public boolean isSafePathWithinWorkspace(Path candidate) {
        if (candidate == null || workspaceRoot == null) return false;
        Path normCandidate = candidate.toAbsolutePath().normalize();
        Path normWorkspace = workspaceRoot.toAbsolutePath().normalize();
        return normCandidate.startsWith(normWorkspace);
    }
}
