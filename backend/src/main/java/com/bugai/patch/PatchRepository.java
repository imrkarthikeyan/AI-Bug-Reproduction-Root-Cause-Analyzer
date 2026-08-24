package com.bugai.patch;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface PatchRepository extends JpaRepository<PatchEntity, UUID> {
    Optional<PatchEntity> findByBugReportId(UUID bugReportId);
}
