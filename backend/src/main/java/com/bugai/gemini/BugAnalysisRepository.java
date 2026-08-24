package com.bugai.gemini;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface BugAnalysisRepository extends JpaRepository<BugAnalysis, UUID> {
    Optional<BugAnalysis> findByBugReportId(UUID bugReportId);
}
