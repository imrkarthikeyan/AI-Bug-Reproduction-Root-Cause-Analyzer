package com.bugai.analysis;

import com.bugai.auth.AuthService;
import com.bugai.auth.dto.AuthResponse;
import com.bugai.auth.dto.RegisterRequest;
import com.bugai.bug.BugReport;
import com.bugai.bug.BugReportRepository;
import com.bugai.bug.BugService;
import com.bugai.bug.BugStatus;
import com.bugai.bug.dto.BugReportDto;
import com.bugai.report.ReportService;
import com.bugai.report.dto.FinalReportDto;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
public class EndToEndTransferBugAnalysisTest {

    @Autowired
    private AuthService authService;

    @Autowired
    private BugService bugService;

    @Autowired
    private AnalysisService analysisService;

    @Autowired
    private BugReportRepository bugReportRepository;

    @Autowired
    private ReportService reportService;

    @Test
    void executeCompleteBugReproductionAndPatchVerificationWorkflow() throws InterruptedException {
        // 1. Register User
        String email = "architect@example.com";
        AuthResponse authResponse = authService.register(new RegisterRequest(email, "password123"));
        assertNotNull(authResponse.getToken());

        // 2. Create Demo Transfer Bug
        BugReportDto bugDto = bugService.createDemoTransferBug(email);
        assertNotNull(bugDto.getId());
        assertEquals(BugStatus.CREATED, bugDto.getStatus());

        // 3. Start Async Analysis Job
        analysisService.startAnalysis(bugDto.getId());

        // 4. Poll until background analysis finishes and transitions status to VERIFIED (max 120 sec)
        BugStatus currentStatus = BugStatus.ANALYZING;
        long startTime = System.currentTimeMillis();
        while (currentStatus != BugStatus.VERIFIED && currentStatus != BugStatus.FAILED && (System.currentTimeMillis() - startTime < 120000)) {
            Thread.sleep(2000);
            BugReport updatedBug = bugReportRepository.findById(bugDto.getId()).orElseThrow();
            currentStatus = updatedBug.getStatus();
        }

        assertEquals(BugStatus.VERIFIED, currentStatus, "Bug status must transition to VERIFIED");

        // 5. Verify Final Structured Report
        FinalReportDto finalReport = reportService.generateFinalReport(bugDto.getId());
        assertNotNull(finalReport);
        assertEquals("VERIFIED", finalReport.getStatus());
        assertEquals("TransferService", finalReport.getAffectedComponent());
        assertTrue(finalReport.getReproductionTestPassed());
        assertFalse(finalReport.getRegressionDetected());
        assertNotNull(finalReport.getGeneratedTestCode());
        assertNotNull(finalReport.getReplacementCode());
    }
}
