package com.bugai.verification;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface VerificationResultRepository extends JpaRepository<VerificationResultEntity, UUID> {
    Optional<VerificationResultEntity> findByBugReportId(UUID bugReportId);
}
