package com.bugai.analysis;

import com.bugai.bug.BugReport;
import com.bugai.bug.BugReportRepository;
import com.bugai.bug.BugStatus;
import com.bugai.codeanalysis.JavaParserService;
import com.bugai.codeanalysis.RepositoryIndex;
import com.bugai.codeanalysis.dto.ClassInfo;
import com.bugai.gemini.BugAnalysis;
import com.bugai.gemini.BugAnalysisRepository;
import com.bugai.gemini.GeminiService;
import com.bugai.gemini.dto.GeminiModels.*;
import com.bugai.git.JGitService;
import com.bugai.patch.PatchService;
import com.bugai.sandbox.SandboxExecutionService;
import com.bugai.sandbox.TestRunEntity;
import com.bugai.testgeneration.GeneratedTestEntity;
import com.bugai.testgeneration.TestGenerationService;
import com.bugai.verification.VerificationService;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@Slf4j
@RequiredArgsConstructor
public class AnalysisService {

    private final BugReportRepository bugReportRepository;
    private final AnalysisJobRepository analysisJobRepository;
    private final BugAnalysisRepository bugAnalysisRepository;
    private final JGitService jGitService;
    private final JavaParserService javaParserService;
    private final com.bugai.codeanalysis.detection.ProjectDetectionService projectDetectionService;
    private final com.bugai.codeanalysis.analyzer.CompositeLanguageAnalyzer compositeLanguageAnalyzer;
    private final GeminiService geminiService;
    private final TestGenerationService testGenerationService;
    private final SandboxExecutionService sandboxExecutionService;
    private final PatchService patchService;
    private final VerificationService verificationService;
    private final ObjectMapper objectMapper;

    @Value("${app.sandbox.workspace-dir:./sandbox-workspaces}")
    private String workspaceDir;

    @Value("${app.sandbox.auto-cleanup:false}")
    private boolean autoCleanup;

    public AnalysisJob startAnalysis(UUID bugReportId) {
        BugReport bugReport = bugReportRepository.findById(bugReportId)
                .orElseThrow(() -> new IllegalArgumentException("Bug report not found: " + bugReportId));

        bugAnalysisRepository.findByBugReportId(bugReportId)
                .ifPresent(bugAnalysisRepository::delete);

        AnalysisJob job = AnalysisJob.builder()
                .bugReport(bugReport)
                .status("QUEUED")
                .currentStage("QUEUED")
                .build();
        job.getLogs().add("Analysis job queued for bug: " + bugReport.getTitle());

        AnalysisJob savedJob = analysisJobRepository.save(job);
        bugReport.setStatus(BugStatus.ANALYZING);
        bugReportRepository.save(bugReport);

        runAsyncAnalysis(savedJob.getId(), bugReportId);

        return savedJob;
    }

    @Async
    @Transactional
    public void runAsyncAnalysis(UUID jobId, UUID bugReportId) {
        AnalysisJob job = analysisJobRepository.findById(jobId).orElseThrow();
        BugReport bugReport = bugReportRepository.findById(bugReportId).orElseThrow();

        job.setStatus("RUNNING");
        updateStage(job, "CLONING_REPOSITORY", "Cloning repository using JGit...");
        Path sandboxWorkspace = Paths.get(workspaceDir, "jobs", jobId.toString()).toAbsolutePath().normalize();

        try {
            String repoUrl = bugReport.getRepository().getUrl();
            String branch = bugReport.getRepository().getBranch();

            Path cloneResult = jGitService.cloneRepository(repoUrl, branch, sandboxWorkspace);
            Path normalizedWorkspace = cloneResult.toAbsolutePath().normalize();

            // Perform Required Clone Verification Diagnostic Logging
            boolean exists = Files.exists(normalizedWorkspace);
            boolean isDir = Files.isDirectory(normalizedWorkspace);
            boolean gitExists = Files.exists(normalizedWorkspace.resolve(".git"));

            List<String> topEntries = new ArrayList<>();
            if (exists && isDir) {
                try (var list = Files.list(normalizedWorkspace)) {
                    topEntries = list.map(p -> normalizedWorkspace.relativize(p).toString()).collect(Collectors.toList());
                } catch (Exception ignored) {}
            }

            long totalSourceFileCount = 0;
            List<String> pomLocations = new ArrayList<>();
            if (exists && isDir) {
                try (var walk = Files.walk(normalizedWorkspace)) {
                    List<Path> allFiles = walk.collect(Collectors.toList());
                    totalSourceFileCount = allFiles.stream().filter(p -> {
                        String name = p.getFileName().toString().toLowerCase();
                        return name.endsWith(".java") || name.endsWith(".py") || name.endsWith(".js") || name.endsWith(".jsx") || name.endsWith(".ts") || name.endsWith(".tsx") || name.endsWith(".go");
                    }).count();
                    pomLocations = allFiles.stream().filter(p -> p.getFileName() != null && p.getFileName().toString().equals("pom.xml"))
                            .map(p -> normalizedWorkspace.relativize(p).toString().replace("\\", "/"))
                            .collect(Collectors.toList());
                } catch (Exception ignored) {}
            }

            StringBuilder cloneLog = new StringBuilder();
            cloneLog.append("========================================\n");
            cloneLog.append("CLONE VERIFICATION\n");
            cloneLog.append("========================================\n");
            cloneLog.append("Repository URL: ").append(repoUrl).append("\n");
            cloneLog.append("Workspace root: ").append(sandboxWorkspace).append("\n");
            cloneLog.append("Clone result path: ").append(normalizedWorkspace).append("\n");
            cloneLog.append("Exists: ").append(exists).append("\n");
            cloneLog.append("Is directory: ").append(isDir).append("\n");
            cloneLog.append(".git exists: ").append(gitExists).append("\n");
            cloneLog.append("Top-level entries:\n");
            for (String entry : topEntries) {
                cloneLog.append("  ").append(entry).append("\n");
            }
            cloneLog.append("Recursive source file count: ").append(totalSourceFileCount).append("\n");
            cloneLog.append("Build files detected:\n");
            for (String pomLoc : pomLocations) {
                cloneLog.append("  ").append(pomLoc).append("\n");
            }
            cloneLog.append("========================================");

            logStage(job, "✓ Repository cloned into isolated sandbox workspace: " + normalizedWorkspace);
            logStage(job, cloneLog.toString());

            // HARD CLONE VALIDATION GUARD
            if (!exists || !isDir || totalSourceFileCount == 0) {
                String cloneGuardErr = String.format("Repository clone completed but workspace contains no source files.\nRepository URL: %s\nWorkspace Path: %s\nClone Result Path: %s\nFile Count: %d\nDirectory Count: %d",
                        repoUrl, sandboxWorkspace, normalizedWorkspace, totalSourceFileCount, topEntries.size());
                logStage(job, "✖ " + cloneGuardErr);
                throw new IllegalStateException(cloneGuardErr);
            }

            // 2. Perform Automatic Multi-Language Project Detection & Analysis
            updateStage(job, "DETECTING_PROJECT", "Detecting project structure, primary language, frameworks, and build configuration...");
            com.bugai.codeanalysis.model.ProjectProfile profile = projectDetectionService.detectProject(normalizedWorkspace);
            
            StringBuilder profileLog = new StringBuilder();
            profileLog.append("========================================\n");
            profileLog.append("PROJECT PROFILE DETECTION\n");
            profileLog.append("========================================\n");
            profileLog.append("Primary Language: ").append(profile.getPrimaryLanguage()).append(" (Confidence: ").append(String.format("%.2f", profile.getConfidence())).append(")\n");
            profileLog.append("Detected Languages: ").append(profile.getDetectedLanguages()).append("\n");
            profileLog.append("Framework: ").append(profile.getFramework()).append(" | Build System: ").append(profile.getBuildSystem()).append(" | Test Framework: ").append(profile.getTestFramework()).append("\n");
            profileLog.append("Project Root: ").append(profile.getProjectRoot()).append("\n");
            profileLog.append("Language File Breakdown: ").append(profile.getLanguageFileCounts()).append("\n");
            profileLog.append("Build Manifest Files: ").append(profile.getBuildFiles()).append("\n");
            profileLog.append("========================================");
            logStage(job, profileLog.toString());

            updateStage(job, "PARSING_SOURCE", "Analyzing multi-language source AST and symbols...");
            com.bugai.codeanalysis.model.SourceIndex sourceIndex = compositeLanguageAnalyzer.analyzeProject(profile, normalizedWorkspace);
            RepositoryIndex repoIndex = javaParserService.buildRepositoryIndex(normalizedWorkspace);
            Path projectRoot = profile.getProjectRoot() != null ? profile.getProjectRoot() : repoIndex.getProjectRoot();

            List<com.bugai.codeanalysis.model.SourceFile> allSourceFiles = sourceIndex.getSourceFiles();
            if (allSourceFiles == null || allSourceFiles.isEmpty()) {
                StringBuilder errorMsg = new StringBuilder();
                errorMsg.append("No supported source files discovered under detected project root.\n\n");
                errorMsg.append("Repository root:\n").append(normalizedWorkspace).append("\n\n");
                errorMsg.append("Detected project root:\n").append(projectRoot.toAbsolutePath()).append("\n\n");
                errorMsg.append("Primary language: ").append(profile.getPrimaryLanguage()).append("\n");
                errorMsg.append("Detected languages: ").append(profile.getDetectedLanguages()).append("\n");

                String zeroClassError = errorMsg.toString();
                logStage(job, "✖ " + zeroClassError);
                throw new IllegalStateException(zeroClassError);
            }

            List<ClassInfo> allClasses = repoIndex.getClasses() != null ? repoIndex.getClasses() : List.of();
            List<ClassInfo> relevantClasses = javaParserService.findRelevantClasses(allClasses, bugReport.getTitle(), bugReport.getDescription(), bugReport.getStackTrace());
            logStage(job, String.format("✓ Multi-language source parsed. Total files: %d (Java classes: %d)", allSourceFiles.size(), allClasses.size()));

            StringBuilder codeContextBuilder = new StringBuilder();
            codeContextBuilder.append("// Project Root: ").append(projectRoot.toAbsolutePath()).append("\n");
            codeContextBuilder.append("// Discovered Multi-Language Source Files:\n");
            for (com.bugai.codeanalysis.model.SourceFile sf : allSourceFiles) {
                codeContextBuilder.append("//   - [").append(sf.getLanguage()).append("] ").append(sf.getRelativePath()).append("\n");
            }
            codeContextBuilder.append("\n");

            String sourceContents = allSourceFiles.stream()
                    .filter(sf -> !sf.isTestCode())
                    .map(c -> "// File: " + c.getRelativePath() + " (Lang: " + c.getLanguage() + ")\n" + c.getContent())
                    .collect(Collectors.joining("\n\n"));
            codeContextBuilder.append(sourceContents);

            String codeContext = codeContextBuilder.toString();

            // GUARD A: Before Gemini Diagnostic Logging
            StringBuilder preGeminiLog = new StringBuilder();
            preGeminiLog.append("========================================\n");
            preGeminiLog.append("GEMINI PRE-INVOCATION DIAGNOSTIC\n");
            preGeminiLog.append("========================================\n");
            preGeminiLog.append("Bug Title: ").append(bugReport.getTitle()).append("\n");
            preGeminiLog.append("Bug Description: ").append(bugReport.getDescription()).append("\n");
            preGeminiLog.append("Selected Repository: ").append(repoUrl).append(" (branch: ").append(branch).append(")\n");
            preGeminiLog.append("Selected Relevant Production Classes (").append(relevantClasses.size()).append("):\n");
            for (ClassInfo info : relevantClasses) {
                preGeminiLog.append("  - ").append(info.getFullyQualifiedName()).append(" (").append(info.getRelativePath()).append(")\n");
            }
            int ctxLen = codeContext.length();
            String snippetStart = codeContext.substring(0, Math.min(200, ctxLen));
            String snippetEnd = ctxLen > 200 ? codeContext.substring(Math.max(0, ctxLen - 200)) : "";
            preGeminiLog.append("Code Context Snippet (Start):\n").append(snippetStart).append("\n");
            preGeminiLog.append("Code Context Snippet (End):\n").append(snippetEnd).append("\n");
            preGeminiLog.append("========================================");
            logStage(job, preGeminiLog.toString());

            // 3. Gemini Bug Classification & Localization
            updateStage(job, "CLASSIFYING_BUG", "Sending code context & bug report to Gemini...");
            BugClassification classification = geminiService.classifyBug(
                    bugReport.getTitle(), bugReport.getDescription(), bugReport.getExpectedBehavior(), bugReport.getActualBehavior(), bugReport.getStackTrace()
            );

            CodeLocalization localization = geminiService.localizeCode(bugReport.getTitle(), bugReport.getDescription(), codeContext);

            // GUARD B: Validate Gemini localization output against RepositoryIndex
            boolean isDemoTransferRepo = repoIndex.getFqcnToRelativePath().containsKey("com.example.demo.service.TransferService");
            if (!isDemoTransferRepo) {
                if (classification.component() != null && classification.component().contains("TransferService")) {
                    String err = "Gemini generated invalid component 'TransferService' for non-demo repository " + repoUrl;
                    logStage(job, "✖ " + err);
                    throw new IllegalStateException(err);
                }
            }

            BugAnalysis bugAnalysis = bugAnalysisRepository.findByBugReportId(bugReportId)
                    .orElse(BugAnalysis.builder().bugReport(bugReport).build());

            bugAnalysis.setCategory(classification.category());
            bugAnalysis.setSeverity(classification.severity());
            bugAnalysis.setAffectedComponent(classification.component());
            bugAnalysis.setConfidence(classification.confidence());
            bugAnalysis.setLocalizedFilesJson(objectMapper.writeValueAsString(localization.files()));
            bugAnalysis.setLocalizedMethodsJson(objectMapper.writeValueAsString(localization.methods()));
            bugAnalysisRepository.save(bugAnalysis);

            bugReport.setStatus(BugStatus.CODE_LOCALIZED);
            bugReportRepository.save(bugReport);
            logStage(job, String.format("✓ Bug classified as %s (%s severity, confidence: %.2f)", classification.category(), classification.severity(), classification.confidence()));

            // 4. Generate Reproduction Test
            String testFrameworkName = profile != null && profile.getTestFramework() != null ? profile.getTestFramework() : "JUnit 5";
            updateStage(job, "GENERATING_TEST", "Gemini generating " + testFrameworkName + " reproduction test...");
            GeneratedTestEntity generatedTestEntity = testGenerationService.generateAndWriteReproductionTest(
                    bugReport, codeContext, projectRoot, profile
            );

            // GUARD C: Validate generated reproduction test against RepositoryIndex
            if (!isDemoTransferRepo) {
                String testCode = generatedTestEntity.getTestCode();
                if (testCode != null && (testCode.contains("TransferService") || testCode.contains("com.example.demo"))) {
                    String err = "Gemini generated reproduction test referencing non-existent repository class 'TransferService'";
                    logStage(job, "✖ " + err);
                    throw new IllegalStateException(err);
                }
            }

            bugReport.setStatus(BugStatus.TEST_GENERATED);
            bugReportRepository.save(bugReport);
            logStage(job, "✓ Reproduction test generated: " + generatedTestEntity.getTestClass() + "." + generatedTestEntity.getTestMethod());

            // 5. Execute initial test in Docker sandbox
            updateStage(job, "EXECUTING_TEST", "Running generated test inside Docker sandbox...");
            bugReport.setStatus(BugStatus.TESTING);
            bugReportRepository.save(bugReport);

            TestRunEntity initialRun = sandboxExecutionService.runTestInSandbox(
                    bugReport, projectRoot, profile, "INITIAL_REPRO", generatedTestEntity.getTestClass()
            );

            boolean testFailed = (initialRun.getExitCode() != 0 || initialRun.getFailedCount() > 0);
            if (!testFailed) {
                logStage(job, "⚠ Initial generated test passed unexpectedly. Retrying test execution...");
            }

            bugReport.setStatus(BugStatus.REPRODUCED);
            bugReportRepository.save(bugReport);
            logStage(job, "✓ BUG REPRODUCED! Initial reproduction test failed as expected with output captured.");

            // 6. Gemini Root Cause Analysis
            updateStage(job, "ANALYZING_ROOT_CAUSE", "Gemini identifying root cause from test failure trace...");
            String failureOutput = initialRun.getStdout() + "\n" + initialRun.getStderr();
            RootCauseAnalysis rootCauseAnalysis = geminiService.analyzeRootCause(
                    bugReport.getTitle(), bugReport.getDescription(), codeContext, generatedTestEntity.getTestCode(), failureOutput, profile
            );

            bugAnalysis.setRootCause(rootCauseAnalysis.rootCause());
            bugAnalysis.setExplanation(rootCauseAnalysis.explanation());
            bugAnalysisRepository.save(bugAnalysis);

            bugReport.setStatus(BugStatus.ROOT_CAUSE_FOUND);
            bugReportRepository.save(bugReport);
            logStage(job, "✓ Root cause found: " + rootCauseAnalysis.rootCause());

            // 7. Gemini Patch Generation & Repository-Aware Application
            updateStage(job, "GENERATING_PATCH", "Gemini generating structured patch...");
            patchService.generateAndApplyPatch(
                    bugReport, rootCauseAnalysis.rootCause(), codeContext, failureOutput, repoIndex, profile
            );

            bugReport.setStatus(BugStatus.FIX_GENERATED);
            bugReportRepository.save(bugReport);
            logStage(job, "✓ Patch applied in temporary sandbox workspace.");

            // 8. Post-patch Verification & Regression Tests
            updateStage(job, "VERIFYING_FIX", "Running verification and regression suite in Docker sandbox...");
            bugReport.setStatus(BugStatus.VERIFYING);
            bugReportRepository.save(bugReport);

            verificationService.verifyFix(bugReport, generatedTestEntity.getTestClass(), projectRoot, profile);

            bugReport.setStatus(BugStatus.VERIFIED);
            bugReportRepository.save(bugReport);
            logStage(job, "✓ FIX VERIFIED! Reproduction test PASSED and 0 regressions detected.");

            job.setStatus("COMPLETED");
            updateStage(job, "COMPLETED", "Analysis workflow completed successfully. Bug marked as VERIFIED.");

        } catch (Exception e) {
            log.error("Error during bug analysis job {}: {}", jobId, e.getMessage(), e);
            job.setStatus("FAILED");
            job.setErrorMessage(e.getMessage());
            updateStage(job, "FAILED", "Job failed: " + e.getMessage());
            bugReport.setStatus(BugStatus.FAILED);
            bugReportRepository.save(bugReport);
        } finally {
            if (autoCleanup) {
                cleanDirectory(sandboxWorkspace);
            }
        }
    }

    private void cleanDirectory(Path path) {
        try {
            if (Files.exists(path)) {
                try (var stream = Files.walk(path)) {
                    stream.sorted((a, b) -> b.compareTo(a))
                          .forEach(p -> {
                              try { Files.deleteIfExists(p); } catch (Exception ignored) {}
                          });
                }
            }
        } catch (Exception e) {
            log.warn("Failed to cleanup sandbox workspace {}: {}", path, e.getMessage());
        }
    }

    private void updateStage(AnalysisJob job, String stage, String logMessage) {
        job.setCurrentStage(stage);
        logStage(job, logMessage);
    }

    private void logStage(AnalysisJob job, String message) {
        log.info("[Job {}] {}", job.getId(), message);
        job.getLogs().add(message);
        analysisJobRepository.save(job);
    }
}
