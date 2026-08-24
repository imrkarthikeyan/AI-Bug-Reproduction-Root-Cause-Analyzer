package com.bugai.gemini.dto;

import java.util.List;

public class GeminiModels {

    public record BugClassification(
            String category,
            String severity,
            String component,
            double confidence
    ) {}

    public record LocalizedFile(
            String path,
            String reason,
            double confidence
    ) {}

    public record LocalizedMethod(
            String file,
            String method,
            String reason
    ) {}

    public record CodeLocalization(
            List<LocalizedFile> files,
            List<LocalizedMethod> methods
    ) {}

    public record GeneratedTest(
            String testClass,
            String testMethod,
            String testCode,
            boolean expectedFailure,
            String reason
    ) {}

    public record RootCauseAnalysis(
            String rootCause,
            String file,
            String method,
            int line,
            String explanation,
            double confidence,
            List<String> evidence
    ) {}

    public record PatchProposal(
            String file,
            int startLine,
            int endLine,
            String replacement,
            String explanation,
            double confidence
    ) {}

    public record VerificationReport(
            boolean fixed,
            boolean reproductionTestPassed,
            boolean regressionDetected,
            String summary,
            double confidence
    ) {}
}
