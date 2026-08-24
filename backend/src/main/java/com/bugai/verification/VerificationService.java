package com.bugai.verification;

import com.bugai.bug.BugReport;
import com.bugai.bug.BugStatus;
import com.bugai.sandbox.SandboxExecutionService;
import com.bugai.sandbox.TestRunEntity;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.file.Path;

@Service
@Slf4j
@RequiredArgsConstructor
public class VerificationService {

    private final SandboxExecutionService sandboxExecutionService;
    private final VerificationResultRepository verificationResultRepository;

    @Transactional
    public VerificationResultEntity verifyFix(BugReport bugReport, String testClass, Path sandboxWorkspace) {
        return verifyFix(bugReport, testClass, sandboxWorkspace, null);
    }

    @Transactional
    public VerificationResultEntity verifyFix(BugReport bugReport, String testClass, Path sandboxWorkspace, com.bugai.codeanalysis.model.ProjectProfile profile) {
        log.info("Starting post-patch verification for bug {}", bugReport.getId());

        // 1. Run reproduction test
        TestRunEntity reproRun = sandboxExecutionService.runTestInSandbox(
                bugReport, sandboxWorkspace, profile, "POST_PATCH_REPRO", testClass
        );

        boolean reproPassed = (reproRun.getExitCode() == 0 && reproRun.getFailedCount() == 0);

        // 2. Run full regression suite
        TestRunEntity regressionRun = sandboxExecutionService.runTestInSandbox(
                bugReport, sandboxWorkspace, profile, "REGRESSION_SUITE", null
        );

        boolean regressionDetected = (regressionRun.getExitCode() != 0 || regressionRun.getFailedCount() > 0);

        boolean verified = reproPassed && !regressionDetected;
        String finalStatus = verified ? BugStatus.VERIFIED.name() : (regressionDetected ? BugStatus.REGRESSION_DETECTED.name() : BugStatus.FAILED.name());

        String summary = String.format(
                "Post-patch verification results: Reproduction test passed=%s, Regression detected=%s. Final status: %s",
                reproPassed, regressionDetected, finalStatus
        );

        VerificationResultEntity result = verificationResultRepository.findByBugReportId(bugReport.getId())
                .orElse(VerificationResultEntity.builder().bugReport(bugReport).build());

        result.setReproductionTestPassed(reproPassed);
        result.setRegressionDetected(regressionDetected);
        result.setSummary(summary);
        result.setConfidence(0.96);
        result.setFinalStatus(finalStatus);

        return verificationResultRepository.save(result);
    }
}
