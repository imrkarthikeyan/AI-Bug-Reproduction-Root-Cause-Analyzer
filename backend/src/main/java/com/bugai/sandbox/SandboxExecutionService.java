package com.bugai.sandbox;

import com.bugai.bug.BugReport;
import com.bugai.codeanalysis.model.ProjectProfile;
import com.bugai.sandbox.strategy.BuildTestStrategy;
import com.bugai.sandbox.strategy.BuildTestStrategyFactory;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
@Slf4j
@RequiredArgsConstructor
public class SandboxExecutionService {

    private final TestRunRepository testRunRepository;
    private final BuildTestStrategyFactory strategyFactory;

    @Value("${app.sandbox.docker-image:maven:3.9-eclipse-temurin-21}")
    private String defaultDockerImage;

    @Transactional
    public TestRunEntity runMavenTestInSandbox(BugReport bugReport, Path workspacePath, String phase, String testClass) {
        return runTestInSandbox(bugReport, workspacePath, null, phase, testClass);
    }

    @Transactional
    public TestRunEntity runTestInSandbox(BugReport bugReport, Path workspacePath, ProjectProfile profile, String phase, String targetTest) {
        BuildTestStrategy strategy = strategyFactory.getStrategy(profile);
        String imageToUse = (profile != null && profile.getDockerImage() != null) ? profile.getDockerImage() : strategy.getDockerImage(profile);
        if (imageToUse == null) imageToUse = defaultDockerImage;

        log.info("Starting sandbox test execution for bug {} [Phase: {}, Target Test: {}, Strategy: {}, Docker Image: {}]",
                bugReport.getId(), phase, targetTest, strategy.getLanguage(), imageToUse);

        long startTime = System.currentTimeMillis();
        ProcessBuilder processBuilder;
        boolean useDocker = checkDockerAvailable();

        if (targetTest != null && !targetTest.isBlank() && !targetTest.matches("^[a-zA-Z0-9_./\\\\-]+$")) {
            throw new IllegalArgumentException("Invalid target test name: " + targetTest);
        }

        String absoluteWorkspace = workspacePath.toAbsolutePath().toString();
        String[] cmdArgs = strategy.getTestCommand(profile, targetTest);

        if (useDocker) {
            log.info("Executing test inside Docker container with image {}", imageToUse);
            String dockerVolume = absoluteWorkspace.replace("\\", "/") + ":/workspace";
            String fullCommandStr = String.join(" ", cmdArgs);

            processBuilder = new ProcessBuilder(
                    "docker", "run", "--rm",
                    "--memory=1024m",
                    "--cpus=1.5",
                    "-v", dockerVolume,
                    "-w", "/workspace",
                    imageToUse,
                    "bash", "-c", fullCommandStr
            );
        } else {
            log.info("Docker daemon unavailable. Fallback to process builder in isolated workspace: {}", absoluteWorkspace);
            List<String> commandList = new ArrayList<>();
            String osName = System.getProperty("os.name").toLowerCase();

            if (osName.contains("win") && cmdArgs[0].equals("mvn")) {
                commandList.add("mvn.cmd");
            } else {
                commandList.add(cmdArgs[0]);
            }
            for (int i = 1; i < cmdArgs.length; i++) {
                commandList.add(cmdArgs[i]);
            }

            processBuilder = new ProcessBuilder(commandList);
            processBuilder.directory(workspacePath.toFile());
        }

        StringBuilder stdoutBuilder = new StringBuilder();
        StringBuilder stderrBuilder = new StringBuilder();
        int exitCode = -1;

        try {
            Process process = processBuilder.start();

            Thread stdOutThread = new Thread(() -> {
                try (BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()))) {
                    String line;
                    while ((line = reader.readLine()) != null) {
                        stdoutBuilder.append(line).append("\n");
                    }
                } catch (Exception ignored) {}
            });

            Thread stdErrThread = new Thread(() -> {
                try (BufferedReader reader = new BufferedReader(new InputStreamReader(process.getErrorStream()))) {
                    String line;
                    while ((line = reader.readLine()) != null) {
                        stderrBuilder.append(line).append("\n");
                    }
                } catch (Exception ignored) {}
            });

            stdOutThread.start();
            stdErrThread.start();

            boolean finished = process.waitFor(5, TimeUnit.MINUTES);
            if (!finished) {
                process.destroyForcibly();
                log.error("Test execution timed out in sandbox workspace");
                stderrBuilder.append("\nExecution timed out after 5 minutes");
            } else {
                exitCode = process.exitValue();
            }

            stdOutThread.join(2000);
            stdErrThread.join(2000);

        } catch (Exception e) {
            log.error("Sandbox execution error: {}", e.getMessage(), e);
            stderrBuilder.append("\nExecution Exception: ").append(e.getMessage());
        }

        long duration = System.currentTimeMillis() - startTime;
        String stdout = stdoutBuilder.toString();
        String stderr = stderrBuilder.toString();

        TestCounts counts = parseTestCounts(stdout);

        TestRunEntity entity = TestRunEntity.builder()
                .bugReport(bugReport)
                .phase(phase)
                .exitCode(exitCode)
                .stdout(stdout)
                .stderr(stderr)
                .totalCount(counts.total)
                .passedCount(counts.passed)
                .failedCount(counts.failed)
                .skippedCount(counts.skipped)
                .executionDurationMs(duration)
                .build();

        log.info("Completed sandbox execution: exitCode={}, passed={}, failed={}, duration={}ms",
                exitCode, counts.passed, counts.failed, duration);

        return testRunRepository.save(entity);
    }

    private boolean checkDockerAvailable() {
        try {
            Process process = new ProcessBuilder("docker", "info").start();
            boolean finished = process.waitFor(2, TimeUnit.SECONDS);
            return finished && process.exitValue() == 0;
        } catch (Exception e) {
            return false;
        }
    }

    private record TestCounts(int total, int passed, int failed, int skipped) {}

    private TestCounts parseTestCounts(String output) {
        if (output == null) return new TestCounts(0, 0, 0, 0);

        Pattern pattern = Pattern.compile("Tests run:\\s*(\\d+),\\s*Failures:\\s*(\\d+),\\s*Errors:\\s*(\\d+),\\s*Skipped:\\s*(\\d+)");
        Matcher matcher = pattern.matcher(output);

        int total = 0, failures = 0, errors = 0, skipped = 0;
        while (matcher.find()) {
            total = Integer.parseInt(matcher.group(1));
            failures = Integer.parseInt(matcher.group(2));
            errors = Integer.parseInt(matcher.group(3));
            skipped = Integer.parseInt(matcher.group(4));
        }

        int totalFailed = failures + errors;
        int passed = Math.max(0, total - totalFailed - skipped);
        return new TestCounts(total, passed, totalFailed, skipped);
    }
}
