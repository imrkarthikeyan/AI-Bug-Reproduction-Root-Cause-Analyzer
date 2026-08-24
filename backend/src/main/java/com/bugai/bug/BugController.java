package com.bugai.bug;

import com.bugai.analysis.AnalysisJob;
import com.bugai.analysis.AnalysisJobRepository;
import com.bugai.analysis.AnalysisService;
import com.bugai.bug.dto.BugReportDto;
import com.bugai.bug.dto.BugReportRequest;
import com.bugai.report.ReportService;
import com.bugai.report.dto.FinalReportDto;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/bugs")
@RequiredArgsConstructor
public class BugController {

    private final BugService bugService;
    private final AnalysisService analysisService;
    private final AnalysisJobRepository analysisJobRepository;
    private final ReportService reportService;

    @PostMapping
    public ResponseEntity<BugReportDto> createBug(
            @Valid @RequestBody BugReportRequest request,
            @AuthenticationPrincipal UserDetails userDetails) {
        return ResponseEntity.ok(bugService.createBugReport(request, userDetails.getUsername()));
    }

    @PostMapping("/demo-transfer")
    public ResponseEntity<BugReportDto> createDemoTransferBug(
            @AuthenticationPrincipal UserDetails userDetails) {
        return ResponseEntity.ok(bugService.createDemoTransferBug(userDetails.getUsername()));
    }

    @GetMapping
    public ResponseEntity<List<BugReportDto>> getUserBugs(
            @AuthenticationPrincipal UserDetails userDetails) {
        return ResponseEntity.ok(bugService.getUserBugReports(userDetails.getUsername()));
    }

    @GetMapping("/{id}")
    public ResponseEntity<BugReportDto> getBugById(
            @PathVariable UUID id,
            @AuthenticationPrincipal UserDetails userDetails) {
        return ResponseEntity.ok(bugService.getBugReportById(id, userDetails.getUsername()));
    }

    @PostMapping("/{id}/analyze")
    public ResponseEntity<Map<String, Object>> analyzeBug(
            @PathVariable UUID id,
            @AuthenticationPrincipal UserDetails userDetails) {
        AnalysisJob job = analysisService.startAnalysis(id);
        return ResponseEntity.ok(Map.of(
                "jobId", job.getId(),
                "status", job.getStatus(),
                "message", "Bug analysis initiated asynchronously."
        ));
    }

    @GetMapping("/{id}/analysis")
    public ResponseEntity<AnalysisJob> getAnalysisJobStatus(@PathVariable UUID id) {
        return analysisJobRepository.findTopByBugReportIdOrderByCreatedAtDesc(id)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.noContent().build());
    }

    @GetMapping("/{id}/report")
    public ResponseEntity<FinalReportDto> getFinalReport(@PathVariable UUID id) {
        return ResponseEntity.ok(reportService.generateFinalReport(id));
    }
}
