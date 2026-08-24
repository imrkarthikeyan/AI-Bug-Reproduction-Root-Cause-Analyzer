package com.bugai.report.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FinalReportDto {
    private UUID bugId;
    private String bugTitle;
    private String bugDescription;
    private String repositoryName;
    private String status;

    private String category;
    private String severity;
    private String affectedComponent;
    private Double classificationConfidence;

    private String rootCause;
    private String rootCauseExplanation;
    private Double rootCauseConfidence;
    private List<String> evidence;

    private String generatedTestClass;
    private String generatedTestMethod;
    private String generatedTestCode;

    private String targetFile;
    private Integer patchStartLine;
    private Integer patchEndLine;
    private String replacementCode;
    private String patchExplanation;

    private Boolean reproductionTestPassed;
    private Boolean regressionDetected;
    private String verificationSummary;
    private Double finalConfidence;

    private Long totalExecutionDurationMs;
    private Instant createdAt;
}
