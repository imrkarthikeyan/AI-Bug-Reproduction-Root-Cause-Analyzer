package com.bugai.bug;

import com.bugai.auth.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface BugReportRepository extends JpaRepository<BugReport, UUID> {
    List<BugReport> findByUserOrderByCreatedAtDesc(User user);
    List<BugReport> findByRepositoryId(UUID repositoryId);
}
