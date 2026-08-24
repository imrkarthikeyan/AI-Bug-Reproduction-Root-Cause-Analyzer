package com.bugai.analysis;

import com.bugai.auth.AuthService;
import com.bugai.auth.User;
import com.bugai.auth.UserRepository;
import com.bugai.auth.dto.RegisterRequest;
import com.bugai.bug.BugReport;
import com.bugai.bug.BugReportRepository;
import com.bugai.bug.BugService;
import com.bugai.bug.BugStatus;
import com.bugai.bug.dto.BugReportDto;
import com.bugai.codeanalysis.JavaParserService;
import com.bugai.codeanalysis.RepositoryIndex;
import com.bugai.gemini.BugAnalysis;
import com.bugai.gemini.BugAnalysisRepository;
import com.bugai.report.ReportService;
import com.bugai.report.dto.FinalReportDto;
import com.bugai.repository.RepositoryEntity;
import com.bugai.repository.RepositoryEntityRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
public class JobIsolationAndPipelineIntegrityTest {

    @Autowired
    private AnalysisService analysisService;

    @Autowired
    private ReportService reportService;

    @Autowired
    private BugReportRepository bugReportRepository;

    @Autowired
    private BugAnalysisRepository bugAnalysisRepository;

    @Autowired
    private AnalysisJobRepository analysisJobRepository;

    @Autowired
    private RepositoryEntityRepository repositoryRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private AuthService authService;

    @Autowired
    private BugService bugService;

    @Autowired
    private JavaParserService javaParserService;

    @Test
    void testA_FailedAstAnalysisStopsPipelineAndNoDataLeakage(@TempDir Path tempDir) throws IOException {
        Path emptyRepo = tempDir.resolve("empty-repo");
        Files.createDirectories(emptyRepo.resolve("src/main/java"));
        Files.writeString(emptyRepo.resolve("pom.xml"), "<project></project>");
        Files.writeString(emptyRepo.resolve("src/main/java/InvalidSyntax.java"), "public class InvalidSyntax { invalid code here }");

        String email = "emptyuser_" + UUID.randomUUID().toString().substring(0, 5) + "@example.com";
        authService.register(new RegisterRequest(email, "password123"));
        User user = userRepository.findByEmail(email).orElseThrow();

        RepositoryEntity repo = repositoryRepository.save(RepositoryEntity.builder()
                .name("EmptyRepo")
                .url(emptyRepo.toUri().toString())
                .branch("main")
                .user(user)
                .build());

        BugReport bugReport = bugReportRepository.save(BugReport.builder()
                .title("WebSocket connection fails when opening the deployed application")
                .description("WebSocket fails immediately on load")
                .repository(repo)
                .status(BugStatus.CREATED)
                .user(user)
                .build());

        AnalysisJob job = analysisService.startAnalysis(bugReport.getId());

        // Wait for async analysis job to finish
        int maxWaitSeconds = 15;
        while (maxWaitSeconds-- > 0) {
            AnalysisJob currentJob = analysisJobRepository.findById(job.getId()).orElseThrow();
            if ("COMPLETED".equals(currentJob.getStatus()) || "FAILED".equals(currentJob.getStatus())) {
                break;
            }
            try { Thread.sleep(1000); } catch (InterruptedException ignored) {}
        }

        AnalysisJob finishedJob = analysisJobRepository.findById(job.getId()).orElseThrow();
        assertEquals("FAILED", finishedJob.getStatus());

        FinalReportDto report = reportService.generateFinalReport(bugReport.getId());
        assertEquals("FAILED", report.getStatus());
        assertNull(report.getCategory());
        assertNull(report.getAffectedComponent());
        assertNull(report.getRootCause());
        assertNull(report.getTargetFile());
        assertNull(report.getReplacementCode());
    }

    @Test
    void testE_HardCloneValidationGuardTriggersOnZeroFiles(@TempDir Path tempDir) throws IOException {
        Path emptyRepo = tempDir.resolve("zero-files-repo");
        Files.createDirectories(emptyRepo);

        String email = "zerouser_" + UUID.randomUUID().toString().substring(0, 5) + "@example.com";
        authService.register(new RegisterRequest(email, "password123"));
        User user = userRepository.findByEmail(email).orElseThrow();

        RepositoryEntity repo = repositoryRepository.save(RepositoryEntity.builder()
                .name("ZeroFilesRepo")
                .url(emptyRepo.toUri().toString())
                .branch("main")
                .user(user)
                .build());

        BugReport bugReport = bugReportRepository.save(BugReport.builder()
                .title("Empty repository bug")
                .description("No source files exist")
                .repository(repo)
                .status(BugStatus.CREATED)
                .user(user)
                .build());

        AnalysisJob job = analysisService.startAnalysis(bugReport.getId());

        int maxWaitSeconds = 15;
        while (maxWaitSeconds-- > 0) {
            AnalysisJob currentJob = analysisJobRepository.findById(job.getId()).orElseThrow();
            if ("COMPLETED".equals(currentJob.getStatus()) || "FAILED".equals(currentJob.getStatus())) {
                break;
            }
            try { Thread.sleep(1000); } catch (InterruptedException ignored) {}
        }

        AnalysisJob finishedJob = analysisJobRepository.findById(job.getId()).orElseThrow();
        assertEquals("FAILED", finishedJob.getStatus());
        assertTrue(finishedJob.getErrorMessage().contains("Repository clone completed but workspace contains no source files"),
                "Should fail with hard clone validation guard error");
    }

    @Test
    void testB_PreviousJobTransferServiceResultsDoNotLeakToFailedWebSocketJob(@TempDir Path tempDir) throws IOException {
        String email = "isolationuser_" + UUID.randomUUID().toString().substring(0, 5) + "@example.com";
        authService.register(new RegisterRequest(email, "password123"));
        User user = userRepository.findByEmail(email).orElseThrow();

        // Setup successful TransferService bug report
        BugReportDto demoDto = bugService.createDemoTransferBug(email);
        BugReport bug1 = bugReportRepository.findById(demoDto.getId()).orElseThrow();

        bugAnalysisRepository.save(BugAnalysis.builder()
                .bugReport(bug1)
                .category("LOGIC_ERROR")
                .severity("HIGH")
                .affectedComponent("TransferService")
                .confidence(0.96)
                .rootCause("Sender balance modification is modified in memory but omitted from persistence layer")
                .explanation("TransferService omits saving updated sender account entity")
                .build());

        // Setup new WebSocket bug report
        RepositoryEntity repo = repositoryRepository.save(RepositoryEntity.builder()
                .name("Voicebridge")
                .url("https://github.com/imrkarthikeyan/Voicebridge")
                .branch("main")
                .user(user)
                .build());

        BugReport bug2 = bugReportRepository.save(BugReport.builder()
                .title("WebSocket connection fails when opening the deployed application")
                .description("WebSocket error")
                .repository(repo)
                .status(BugStatus.CREATED)
                .user(user)
                .build());

        FinalReportDto report2 = reportService.generateFinalReport(bug2.getId());

        // Assert bug2 report MUST NOT contain TransferService or LOGIC_ERROR
        assertNull(report2.getCategory());
        assertNull(report2.getAffectedComponent());
        assertNull(report2.getRootCause());
        assertNull(report2.getTargetFile());
        assertNull(report2.getReplacementCode());
    }

    @Test
    void testD_VoiceBridgeMonorepoSelectsBackendModuleOverFrontend() throws IOException {
        Path voiceBridgePath = Paths.get("scratch", "voicebridge-inspect");
        if (Files.exists(voiceBridgePath)) {
            Path detectedRoot = javaParserService.detectProjectRoot(voiceBridgePath);
            assertTrue(detectedRoot.toString().endsWith("backend"), "Should select backend/ as project root for VoiceBridge");

            RepositoryIndex index = javaParserService.buildRepositoryIndex(voiceBridgePath);
            assertTrue(index.getDiscoveredJavaFilesCount() > 0, "Discovered Java files should be > 0");
            assertTrue(index.getClasses().size() > 0, "Discovered classes should be > 0");
        }
    }

    @Test
    void test_VoiceBridgeWebSocketBugMustNotProduceTransferServiceArtifact(@TempDir Path tempDir) throws IOException {
        Path mockVoiceBridge = tempDir.resolve("voicebridge-repo");
        Path backendSrc = mockVoiceBridge.resolve(Paths.get("backend", "src", "main", "java", "com", "voicebridge", "config"));
        Path frontendSrc = mockVoiceBridge.resolve(Paths.get("frontend", "src"));
        Files.createDirectories(backendSrc);
        Files.createDirectories(frontendSrc);

        Files.writeString(mockVoiceBridge.resolve(Paths.get("backend", "pom.xml")), "<project></project>");
        Files.writeString(backendSrc.resolve("WebSocketConfig.java"), """
                package com.voicebridge.config;

                public class WebSocketConfig {
                    public void registerStompEndpoints() {}
                }
                """);

        String email = "vbuser_" + UUID.randomUUID().toString().substring(0, 5) + "@example.com";
        authService.register(new RegisterRequest(email, "password123"));
        User user = userRepository.findByEmail(email).orElseThrow();

        RepositoryEntity repo = repositoryRepository.save(RepositoryEntity.builder()
                .name("VoicebridgeMock")
                .url(mockVoiceBridge.toUri().toString())
                .branch("main")
                .user(user)
                .build());

        BugReport bugReport = bugReportRepository.save(BugReport.builder()
                .title("WebSocket connection fails when opening the deployed application")
                .description("WebSocket connection fails with wss protocol error")
                .repository(repo)
                .status(BugStatus.CREATED)
                .user(user)
                .build());

        AnalysisJob job = analysisService.startAnalysis(bugReport.getId());

        int maxWaitSeconds = 15;
        while (maxWaitSeconds-- > 0) {
            AnalysisJob currentJob = analysisJobRepository.findById(job.getId()).orElseThrow();
            if ("COMPLETED".equals(currentJob.getStatus()) || "FAILED".equals(currentJob.getStatus())) {
                break;
            }
            try { Thread.sleep(1000); } catch (InterruptedException ignored) {}
        }

        AnalysisJob finishedJob = analysisJobRepository.findById(job.getId()).orElseThrow();
        String logsText = String.join("\n", finishedJob.getLogs());

        assertFalse(logsText.contains("TransferService"), "Logs MUST NOT contain TransferService");
        assertFalse(logsText.contains("com.example.demo"), "Logs MUST NOT contain com.example.demo");
        assertFalse(logsText.contains("accountRepository.save(sender)"), "Logs MUST NOT contain accountRepository.save(sender)");

        FinalReportDto report = reportService.generateFinalReport(bugReport.getId());
        if (report.getAffectedComponent() != null) {
            assertFalse(report.getAffectedComponent().contains("TransferService"), "Report MUST NOT reference TransferService");
        }
        if (report.getTargetFile() != null) {
            assertFalse(report.getTargetFile().contains("TransferService"), "Report target file MUST NOT reference TransferService");
        }
    }

    @Test
    void test_MissingGeminiConfigCausesCleanFailedJobAndNoFakeArtifacts(@TempDir Path tempDir) throws IOException {
        Path customRepo = tempDir.resolve("custom-repo");
        Path mainSrc = customRepo.resolve(Paths.get("src", "main", "java", "com", "mycorp", "service"));
        Files.createDirectories(mainSrc);

        Files.writeString(customRepo.resolve("pom.xml"), "<project></project>");
        Files.writeString(mainSrc.resolve("OrderService.java"), """
                package com.mycorp.service;

                public class OrderService {
                    public void processOrder() {}
                }
                """);

        String email = "missinggemini_" + UUID.randomUUID().toString().substring(0, 5) + "@example.com";
        authService.register(new RegisterRequest(email, "password123"));
        User user = userRepository.findByEmail(email).orElseThrow();

        RepositoryEntity repo = repositoryRepository.save(RepositoryEntity.builder()
                .name("CustomRepo")
                .url(customRepo.toUri().toString())
                .branch("main")
                .user(user)
                .build());

        BugReport bugReport = bugReportRepository.save(BugReport.builder()
                .title("Order processing deadlock under high load")
                .description("Deadlock occurs in processOrder")
                .repository(repo)
                .status(BugStatus.CREATED)
                .user(user)
                .build());

        AnalysisJob job = analysisService.startAnalysis(bugReport.getId());

        int maxWaitSeconds = 15;
        while (maxWaitSeconds-- > 0) {
            AnalysisJob currentJob = analysisJobRepository.findById(job.getId()).orElseThrow();
            if ("COMPLETED".equals(currentJob.getStatus()) || "FAILED".equals(currentJob.getStatus())) {
                break;
            }
            try { Thread.sleep(1000); } catch (InterruptedException ignored) {}
        }

        AnalysisJob finishedJob = analysisJobRepository.findById(job.getId()).orElseThrow();
        assertEquals("FAILED", finishedJob.getStatus(), "Job must be FAILED when Gemini API is unconfigured/unavailable");
        assertNotNull(finishedJob.getErrorMessage(), "Job must contain failure error message");
        assertTrue(finishedJob.getErrorMessage().contains("Gemini API key is not configured") || finishedJob.getErrorMessage().contains("Gemini API call failed"),
                "Error message must state Gemini failure reason");

        FinalReportDto report = reportService.generateFinalReport(bugReport.getId());
        assertNull(report.getRootCause(), "No fake root cause must be generated");
        assertNull(report.getTargetFile(), "No fake patch target file must be generated");
        assertNull(report.getReplacementCode(), "No fake patch replacement code must be generated");
    }
}
