package com.bugai.analysis;

import com.bugai.codeanalysis.JavaParserService;
import com.bugai.codeanalysis.analyzer.*;
import com.bugai.codeanalysis.detection.ProjectDetectionService;
import com.bugai.codeanalysis.model.LanguageType;
import com.bugai.codeanalysis.model.ProjectProfile;
import com.bugai.codeanalysis.model.SourceIndex;
import com.bugai.git.JGitService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class StudentActionsIntegrationTest {

    private final JGitService jGitService = new JGitService();
    private final ProjectDetectionService detectionService = new ProjectDetectionService();
    private final JavaParserService javaParserService = new JavaParserService();

    @Test
    void testStudentActionsRepositoryDetectionAndAnalysis(@TempDir Path tempDir) throws Exception {
        String repoUrl = "https://github.com/imrkarthikeyan/Student-Actions";
        String branch = "main";

        Path cloneResult = jGitService.cloneRepository(repoUrl, branch, tempDir);
        assertNotNull(cloneResult);

        ProjectProfile profile = detectionService.detectProject(cloneResult);
        assertNotNull(profile);
        assertTrue(profile.getConfidence() > 0.0, "Project profile confidence should be > 0");

        CompositeLanguageAnalyzer compositeAnalyzer = new CompositeLanguageAnalyzer(List.of(
                new JavaLanguageAnalyzer(javaParserService),
                new PythonLanguageAnalyzer(),
                new JavaScriptLanguageAnalyzer(),
                new TypeScriptLanguageAnalyzer(),
                new GoLanguageAnalyzer()
        ));

        SourceIndex index = compositeAnalyzer.analyzeProject(profile, cloneResult);
        assertNotNull(index);
        assertNotNull(index.getSourceFiles());
        assertFalse(index.getSourceFiles().isEmpty(), "Workspace should contain non-zero multi-language source files");

        System.out.println("=== Student-Actions Integration Test Result ===");
        System.out.println("Primary Language: " + profile.getPrimaryLanguage());
        System.out.println("Detected Languages: " + profile.getDetectedLanguages());
        System.out.println("Discovered Files Count: " + index.getSourceFiles().size());
        System.out.println("Python File Count: " + index.getFileCountForLanguage(LanguageType.PYTHON));
        System.out.println("JavaScript File Count: " + index.getFileCountForLanguage(LanguageType.JAVASCRIPT));
    }
}
