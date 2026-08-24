package com.bugai.codeanalysis.analyzer;

import com.bugai.codeanalysis.model.*;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.nio.file.Path;
import java.util.*;

@Service
@Slf4j
public class CompositeLanguageAnalyzer {

    private final List<LanguageAnalyzer> analyzers;

    public CompositeLanguageAnalyzer(List<LanguageAnalyzer> analyzers) {
        this.analyzers = analyzers;
    }

    public SourceIndex analyzeProject(ProjectProfile profile, Path workspaceRoot) {
        log.info("=== Composite Multi-Language Analysis Starting ===");
        log.info("Primary Language: {}", profile.getPrimaryLanguage());
        log.info("Detected Languages: {}", profile.getDetectedLanguages());

        List<SourceFile> allSourceFiles = new ArrayList<>();
        Map<String, String> mergedSymbolMap = new HashMap<>();
        List<String> parseErrors = new ArrayList<>();
        Path selectedProjectRoot = profile.getProjectRoot() != null ? profile.getProjectRoot() : workspaceRoot;

        for (LanguageAnalyzer analyzer : analyzers) {
            if (analyzer.supports(profile)) {
                try {
                    log.info("Executing analyzer for language: {}", analyzer.getLanguage());
                    SourceIndex subIndex = analyzer.analyze(profile, workspaceRoot);
                    if (subIndex != null && subIndex.getSourceFiles() != null) {
                        allSourceFiles.addAll(subIndex.getSourceFiles());
                    }
                    if (subIndex != null && subIndex.getSymbolToRelativePath() != null) {
                        mergedSymbolMap.putAll(subIndex.getSymbolToRelativePath());
                    }
                    if (subIndex != null && subIndex.getParseErrors() != null) {
                        parseErrors.addAll(subIndex.getParseErrors());
                    }
                    if (subIndex != null && subIndex.getProjectRoot() != null && profile.getPrimaryLanguage() == analyzer.getLanguage()) {
                        selectedProjectRoot = subIndex.getProjectRoot();
                    }
                } catch (Exception e) {
                    log.error("LanguageAnalyzer [{}] failed during execution: {}", analyzer.getLanguage(), e.getMessage(), e);
                    parseErrors.add("Analyzer " + analyzer.getLanguage() + " failed: " + e.getMessage());
                }
            }
        }

        log.info("Composite Analysis Complete. Total Multi-Language Source Files: {}", allSourceFiles.size());

        return SourceIndex.builder()
                .repositoryRoot(workspaceRoot)
                .projectRoot(selectedProjectRoot)
                .projectProfile(profile)
                .sourceFiles(allSourceFiles)
                .symbolToRelativePath(mergedSymbolMap)
                .parseErrors(parseErrors)
                .build();
    }

    public List<SourceFile> findRelevantFiles(ProjectProfile profile, String bugTitle, String bugDescription, String stackTrace, SourceIndex index) {
        List<SourceFile> relevantFiles = new ArrayList<>();
        if (index == null || index.getSourceFiles() == null) return relevantFiles;

        for (LanguageAnalyzer analyzer : analyzers) {
            if (analyzer.supports(profile)) {
                List<SourceFile> langFiles = analyzer.findRelevantFiles(profile, bugTitle, bugDescription, stackTrace, index);
                if (langFiles != null) {
                    relevantFiles.addAll(langFiles);
                }
            }
        }

        if (relevantFiles.isEmpty()) {
            relevantFiles = index.getProductionFiles().stream().limit(15).toList();
        }

        return relevantFiles;
    }
}
