package com.bugai.bug;

import com.bugai.auth.User;
import com.bugai.auth.UserRepository;
import com.bugai.bug.dto.BugReportDto;
import com.bugai.bug.dto.BugReportRequest;
import com.bugai.repository.RepositoryEntity;
import com.bugai.repository.RepositoryEntityRepository;
import com.bugai.repository.RepositoryService;
import com.bugai.repository.dto.RepositoryDto;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class BugService {

    private final BugReportRepository bugReportRepository;
    private final RepositoryEntityRepository repositoryRepository;
    private final UserRepository userRepository;
    private final RepositoryService repositoryService;

    @Transactional
    public BugReportDto createBugReport(BugReportRequest request, String userEmail) {
        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new IllegalArgumentException("User not found: " + userEmail));

        RepositoryEntity repository = repositoryRepository.findById(request.getRepositoryId())
                .orElseThrow(() -> new IllegalArgumentException("Repository not found: " + request.getRepositoryId()));

        BugReport bugReport = BugReport.builder()
                .repository(repository)
                .title(request.getTitle())
                .description(request.getDescription())
                .expectedBehavior(request.getExpectedBehavior())
                .actualBehavior(request.getActualBehavior())
                .stackTrace(request.getStackTrace())
                .environment(request.getEnvironment() != null ? request.getEnvironment() : "Java 21 / Spring Boot 3")
                .status(BugStatus.CREATED)
                .user(user)
                .build();

        BugReport saved = bugReportRepository.save(bugReport);
        return mapToDto(saved);
    }

    public List<BugReportDto> getUserBugReports(String userEmail) {
        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new IllegalArgumentException("User not found: " + userEmail));

        return bugReportRepository.findByUserOrderByCreatedAtDesc(user).stream()
                .map(this::mapToDto)
                .collect(Collectors.toList());
    }

    public BugReportDto getBugReportById(UUID id, String userEmail) {
        BugReport bugReport = bugReportRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Bug report not found: " + id));

        return mapToDto(bugReport);
    }

    @Transactional
    public BugReportDto createDemoTransferBug(String userEmail) {
        RepositoryDto demoRepo = repositoryService.createDemoRepositoryIfNotExist(userEmail);

        BugReportRequest request = BugReportRequest.builder()
                .repositoryId(demoRepo.getId())
                .title("Transfer service does not reduce or persist sender balance")
                .description("When transferring ₹5,000 from Account A (₹10,000) to Account B (₹2,000), the receiver's balance increases to ₹7,000 but the sender's balance is not persisted and remains ₹10,000.")
                .expectedBehavior("Sender balance should be reduced to ₹5,000 and saved in the database.")
                .actualBehavior("Sender balance remains ₹10,000 after transfer.")
                .stackTrace("org.opentest4j.AssertionFailedError: Expected balance: <5000.00> but was: <10000.00>")
                .environment("Java 21 / Spring Boot 3 / H2 Database")
                .build();

        return createBugReport(request, userEmail);
    }

    private BugReportDto mapToDto(BugReport entity) {
        return BugReportDto.builder()
                .id(entity.getId())
                .repositoryId(entity.getRepository().getId())
                .repositoryName(entity.getRepository().getName())
                .title(entity.getTitle())
                .description(entity.getDescription())
                .expectedBehavior(entity.getExpectedBehavior())
                .actualBehavior(entity.getActualBehavior())
                .stackTrace(entity.getStackTrace())
                .environment(entity.getEnvironment())
                .status(entity.getStatus())
                .createdAt(entity.getCreatedAt())
                .updatedAt(entity.getUpdatedAt())
                .build();
    }
}
