package com.bugai.testgeneration;

import com.bugai.bug.BugReport;
import com.bugai.gemini.GeminiService;
import com.bugai.gemini.dto.GeminiModels.GeneratedTest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

@Service
@Slf4j
@RequiredArgsConstructor
public class TestGenerationService {

    private final GeminiService geminiService;
    private final GeneratedTestRepository generatedTestRepository;

    @Transactional
    public GeneratedTestEntity generateAndWriteReproductionTest(BugReport bugReport, String codeContext, Path projectRoot) throws IOException {
        return generateAndWriteReproductionTest(bugReport, codeContext, projectRoot, null);
    }

    @Transactional
    public GeneratedTestEntity generateAndWriteReproductionTest(BugReport bugReport, String codeContext, Path projectRoot, com.bugai.codeanalysis.model.ProjectProfile profile) throws IOException {
        log.info("Generating reproduction test for bug: {}", bugReport.getTitle());

        GeneratedTest generatedTest = geminiService.generateReproductionTest(
                bugReport.getTitle(),
                bugReport.getDescription(),
                bugReport.getExpectedBehavior(),
                bugReport.getActualBehavior(),
                codeContext,
                profile
        );

        Path testFilePath;
        com.bugai.codeanalysis.model.LanguageType primaryLang = profile != null ? profile.getPrimaryLanguage() : com.bugai.codeanalysis.model.LanguageType.JAVA;

        if (primaryLang == com.bugai.codeanalysis.model.LanguageType.PYTHON) {
            Path testDir = projectRoot.resolve("tests");
            if (!Files.exists(testDir)) {
                testDir = projectRoot.resolve("backend").resolve("tests");
                if (!Files.exists(testDir)) {
                    testDir = projectRoot.resolve("tests");
                }
            }
            Files.createDirectories(testDir);
            String testFileName = generatedTest.testClass().endsWith(".py") ? generatedTest.testClass() : "test_" + generatedTest.testClass().toLowerCase() + ".py";
            testFilePath = testDir.resolve(testFileName);
        } else if (primaryLang == com.bugai.codeanalysis.model.LanguageType.JAVASCRIPT || primaryLang == com.bugai.codeanalysis.model.LanguageType.TYPESCRIPT) {
            Path testDir = projectRoot.resolve(Paths.get("src", "__tests__"));
            if (!Files.exists(testDir.getParent())) {
                testDir = projectRoot.resolve("frontend").resolve(Paths.get("src", "__tests__"));
            }
            Files.createDirectories(testDir);
            String ext = primaryLang == com.bugai.codeanalysis.model.LanguageType.TYPESCRIPT ? ".test.ts" : ".test.js";
            String testFileName = generatedTest.testClass().endsWith(ext) ? generatedTest.testClass() : generatedTest.testClass() + ext;
            testFilePath = testDir.resolve(testFileName);
        } else if (primaryLang == com.bugai.codeanalysis.model.LanguageType.GO) {
            Files.createDirectories(projectRoot);
            String testFileName = generatedTest.testClass().endsWith("_test.go") ? generatedTest.testClass() : generatedTest.testClass().toLowerCase() + "_test.go";
            testFilePath = projectRoot.resolve(testFileName);
        } else {
            String packagePath = extractPackagePath(generatedTest.testCode());
            Path testDir = projectRoot.resolve(Paths.get("src", "test", "java")).resolve(packagePath);
            Files.createDirectories(testDir);
            testFilePath = testDir.resolve(generatedTest.testClass() + ".java");
        }

        Files.writeString(testFilePath, generatedTest.testCode());
        log.info("Wrote generated reproduction test to {}", testFilePath.toAbsolutePath());

        GeneratedTestEntity entity = generatedTestRepository.findByBugReportId(bugReport.getId())
                .orElse(GeneratedTestEntity.builder().bugReport(bugReport).build());

        entity.setTestClass(generatedTest.testClass());
        entity.setTestMethod(generatedTest.testMethod());
        entity.setTestCode(generatedTest.testCode());
        entity.setExpectedFailure(generatedTest.expectedFailure());
        entity.setReason(generatedTest.reason());

        return generatedTestRepository.save(entity);
    }

    private String extractPackagePath(String code) {
        if (code == null) return "";
        for (String line : code.split("\n")) {
            String trimmed = line.trim();
            if (trimmed.startsWith("package ")) {
                int endIdx = trimmed.indexOf(';');
                if (endIdx != -1) {
                    String pkg = trimmed.substring(8, endIdx).trim();
                    return pkg.replace('.', '/');
                }
            }
        }
        return "";
    }
}
