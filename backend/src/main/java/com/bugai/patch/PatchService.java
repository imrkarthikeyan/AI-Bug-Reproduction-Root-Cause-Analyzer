package com.bugai.patch;

import com.bugai.bug.BugReport;
import com.bugai.codeanalysis.RepositoryIndex;
import com.bugai.gemini.GeminiService;
import com.bugai.gemini.dto.GeminiModels.PatchProposal;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
@Slf4j
@RequiredArgsConstructor
public class PatchService {

    private final GeminiService geminiService;
    private final PatchRepository patchRepository;

    @Transactional
    public PatchEntity generateAndApplyPatch(BugReport bugReport, String rootCause, String codeContext, String testOutput, RepositoryIndex repoIndex) throws IOException {
        return generateAndApplyPatch(bugReport, rootCause, codeContext, testOutput, repoIndex, null);
    }

    @Transactional
    public PatchEntity generateAndApplyPatch(BugReport bugReport, String rootCause, String codeContext, String testOutput, RepositoryIndex repoIndex, com.bugai.codeanalysis.model.ProjectProfile profile) throws IOException {
        log.info("Generating patch for bug: {}", bugReport.getId());

        PatchProposal proposal = geminiService.generatePatch(rootCause, codeContext, testOutput, profile);
        String requestedFile = proposal.file();

        Path targetFilePath = resolvePatchTarget(repoIndex, requestedFile);

        log.info("Patch target requested: {}", requestedFile);
        log.info("Resolved file: {}", targetFilePath.toAbsolutePath());
        log.info("File exists: {}", Files.exists(targetFilePath));

        if (!Files.exists(targetFilePath) || !Files.isRegularFile(targetFilePath)) {
            log.error("Patch target file not found or invalid: {}", targetFilePath);
            throw new IOException("Patch target file not found or invalid: " + targetFilePath);
        }

        if (repoIndex != null && !repoIndex.isSafePathWithinWorkspace(targetFilePath)) {
            log.error("Rejecting target outside workspace: {}", targetFilePath);
            throw new IOException("Forbidden patch target path outside workspace: " + targetFilePath);
        }

        applyLineReplacement(targetFilePath, proposal.startLine(), proposal.endLine(), proposal.replacement());
        log.info("Applied patch to target file: {}", targetFilePath.toAbsolutePath());

        Path projectRoot = repoIndex != null && repoIndex.getProjectRoot() != null ? repoIndex.getProjectRoot() : repoIndex.getWorkspaceRoot();
        String savedRelPath = projectRoot != null ? projectRoot.relativize(targetFilePath).toString().replace("\\", "/") : requestedFile;

        PatchEntity patchEntity = patchRepository.findByBugReportId(bugReport.getId())
                .orElse(PatchEntity.builder().bugReport(bugReport).build());

        patchEntity.setTargetFile(savedRelPath);
        patchEntity.setStartLine(proposal.startLine());
        patchEntity.setEndLine(proposal.endLine());
        patchEntity.setReplacementCode(proposal.replacement());
        patchEntity.setExplanation(proposal.explanation());
        patchEntity.setConfidence(proposal.confidence());

        return patchRepository.save(patchEntity);
    }

    public Path resolvePatchTarget(RepositoryIndex repoIndex, String requestedFile) throws IOException {
        if (requestedFile == null || requestedFile.isBlank()) {
            throw new IOException("Patch target path is empty or null");
        }

        // Path Traversal Security Checks
        String normalized = requestedFile.replace("\\", "/").trim();
        if (normalized.contains("..")) {
            log.error("Rejecting patch request with path traversal component: {}", requestedFile);
            throw new IOException("Invalid patch target path containing '..': " + requestedFile);
        }

        Path requestedPath = Paths.get(requestedFile);
        if (requestedPath.isAbsolute()) {
            if (repoIndex != null && repoIndex.isSafePathWithinWorkspace(requestedPath) && Files.exists(requestedPath)) {
                return requestedPath.normalize();
            } else {
                log.error("Rejecting absolute path outside workspace root: {}", requestedFile);
                throw new IOException("Forbidden absolute patch path outside workspace: " + requestedFile);
            }
        }

        if (repoIndex != null) {
            Optional<Path> resolved = repoIndex.resolveFilePath(requestedFile);
            if (resolved.isPresent()) {
                Path found = resolved.get();
                if (repoIndex.isSafePathWithinWorkspace(found) && Files.exists(found) && Files.isRegularFile(found)) {
                    return found;
                }
            }
            Path directWorkspaceFile = repoIndex.getWorkspaceRoot().resolve(normalized).normalize();
            if (repoIndex.isSafePathWithinWorkspace(directWorkspaceFile) && Files.exists(directWorkspaceFile) && Files.isRegularFile(directWorkspaceFile)) {
                return directWorkspaceFile;
            }
            if (repoIndex.getProjectRoot() != null) {
                Path directProjectFile = repoIndex.getProjectRoot().resolve(normalized).normalize();
                if (repoIndex.isSafePathWithinWorkspace(directProjectFile) && Files.exists(directProjectFile) && Files.isRegularFile(directProjectFile)) {
                    return directProjectFile;
                }
            }
        }

        Path projectRoot = repoIndex != null ? repoIndex.getProjectRoot() : null;
        String availableClasses = (repoIndex != null && repoIndex.getClasses() != null && !repoIndex.getClasses().isEmpty())
                ? repoIndex.getClasses().stream().map(c -> c.getFullyQualifiedName() + " -> " + c.getRelativePath()).collect(Collectors.joining("; "))
                : "None";

        String detailedError = String.format(
                "Patch target file not found or unresolvable in repository index:\nRequested target: %s\nDetected project root: %s\nAvailable matching classes/files: %s\nReason resolution failed: Requested path does not resolve to an existing source file under project root.",
                requestedFile,
                projectRoot != null ? projectRoot.toAbsolutePath().toString() : "Unknown",
                availableClasses
        );

        log.error(detailedError);
        throw new IOException(detailedError);
    }

    private void applyLineReplacement(Path filePath, int startLine, int endLine, String replacement) throws IOException {
        List<String> lines = Files.readAllLines(filePath);
        List<String> newLines = new ArrayList<>();

        for (int i = 0; i < lines.size(); i++) {
            int currentLineNum = i + 1;
            if (currentLineNum >= startLine && currentLineNum <= endLine) {
                if (currentLineNum == startLine) {
                    newLines.add(replacement);
                }
                // Skip replaced lines between startLine and endLine
            } else {
                newLines.add(lines.get(i));
            }
        }

        Files.write(filePath, newLines);
    }
}
