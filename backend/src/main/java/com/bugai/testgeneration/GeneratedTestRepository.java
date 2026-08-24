package com.bugai.testgeneration;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface GeneratedTestRepository extends JpaRepository<GeneratedTestEntity, UUID> {
    Optional<GeneratedTestEntity> findByBugReportId(UUID bugReportId);
}
