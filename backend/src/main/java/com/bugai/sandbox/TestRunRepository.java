package com.bugai.sandbox;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface TestRunRepository extends JpaRepository<TestRunEntity, UUID> {
    List<TestRunEntity> findByBugReportIdOrderByCreatedAtDesc(UUID bugReportId);
}
