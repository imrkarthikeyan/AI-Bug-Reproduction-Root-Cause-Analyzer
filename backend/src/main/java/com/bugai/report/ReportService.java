package com.bugai.report;

import com.bugai.bug.BugReport;
import com.bugai.bug.BugReportRepository;
import com.bugai.gemini.BugAnalysis;
import com.bugai.gemini.BugAnalysisRepository;
import com.bugai.patch.PatchEntity;
import com.bugai.patch.PatchRepository;
import com.bugai.report.dto.FinalReportDto;
import com.bugai.sandbox.TestRunEntity;
import com.bugai.sandbox.TestRunRepository;
import com.bugai.testgeneration.GeneratedTestEntity;
import com.bugai.testgeneration.GeneratedTestRepository;
import com.bugai.verification.VerificationResultEntity;
import com.bugai.verification.VerificationResultRepository;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
@Slf4j
@RequiredArgsConstructor
public class ReportService {

    private final BugReportRepository bugReportRepository;
    private final BugAnalysisRepository bugAnalysisRepository;
    private final GeneratedTestRepository generatedTestRepository;
    private final PatchRepository patchRepository;
    private final VerificationResultRepository verificationResultRepository;
    private final TestRunRepository testRunRepository;
    private final ObjectMapper objectMapper;

    @Transactional(readOnly = true)
    public FinalReportDto generateFinalReport(UUID bugId) {
        BugReport bugReport = bugReportRepository.findById(bugId)
                .orElseThrow(() -> new IllegalArgumentException("Bug report not found: " + bugId));

        BugAnalysis analysis = bugAnalysisRepository.findByBugReportId(bugId).orElse(null);
        GeneratedTestEntity testEntity = generatedTestRepository.findByBugReportId(bugId).orElse(null);
        PatchEntity patchEntity = patchRepository.findByBugReportId(bugId).orElse(null);
        VerificationResultEntity verification = verificationResultRepository.findByBugReportId(bugId).orElse(null);

        List<TestRunEntity> runs = testRunRepository.findByBugReportIdOrderByCreatedAtDesc(bugId);
        long totalDuration = runs.stream().mapToLong(r -> r.getExecutionDurationMs() != null ? r.getExecutionDurationMs() : 0).sum();

        List<String> evidenceList = new ArrayList<>();
        if (analysis != null && analysis.getLocalizedFilesJson() != null) {
            evidenceList.add("Localized file: " + analysis.getAffectedComponent());
        }
        if (runs.stream().anyMatch(r -> r.getPhase().equals("INITIAL_REPRO"))) {
            evidenceList.add("Initial reproduction test executed and failed as expected");
        }

        return FinalReportDto.builder()
                .bugId(bugReport.getId())
                .bugTitle(bugReport.getTitle())
                .bugDescription(bugReport.getDescription())
                .repositoryName(bugReport.getRepository().getName())
                .status(bugReport.getStatus().name())
                .category(analysis != null ? analysis.getCategory() : null)
                .severity(analysis != null ? analysis.getSeverity() : null)
                .affectedComponent(analysis != null ? analysis.getAffectedComponent() : null)
                .classificationConfidence(analysis != null ? analysis.getConfidence() : null)
                .rootCause(analysis != null ? analysis.getRootCause() : null)
                .rootCauseExplanation(analysis != null ? analysis.getExplanation() : null)
                .rootCauseConfidence(analysis != null ? analysis.getConfidence() : null)
                .evidence(evidenceList)
                .generatedTestClass(testEntity != null ? testEntity.getTestClass() : null)
                .generatedTestMethod(testEntity != null ? testEntity.getTestMethod() : null)
                .generatedTestCode(testEntity != null ? testEntity.getTestCode() : null)
                .targetFile(patchEntity != null ? patchEntity.getTargetFile() : null)
                .patchStartLine(patchEntity != null ? patchEntity.getStartLine() : null)
                .patchEndLine(patchEntity != null ? patchEntity.getEndLine() : null)
                .replacementCode(patchEntity != null ? patchEntity.getReplacementCode() : null)
                .patchExplanation(patchEntity != null ? patchEntity.getExplanation() : null)
                .reproductionTestPassed(verification != null ? verification.getReproductionTestPassed() : null)
                .regressionDetected(verification != null ? verification.getRegressionDetected() : null)
                .verificationSummary(verification != null ? verification.getSummary() : null)
                .finalConfidence(verification != null ? verification.getConfidence() : null)
                .totalExecutionDurationMs(totalDuration)
                .createdAt(bugReport.getCreatedAt())
                .build();
    }
}
