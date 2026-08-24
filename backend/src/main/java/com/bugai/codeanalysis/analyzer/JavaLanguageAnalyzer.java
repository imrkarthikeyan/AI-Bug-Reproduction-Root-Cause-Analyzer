package com.bugai.codeanalysis.analyzer;

import com.bugai.codeanalysis.JavaParserService;
import com.bugai.codeanalysis.dto.ClassInfo;
import com.bugai.codeanalysis.model.*;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

@Component
@Slf4j
public class JavaLanguageAnalyzer implements LanguageAnalyzer {

    private final JavaParserService javaParserService;

    public JavaLanguageAnalyzer(JavaParserService javaParserService) {
        this.javaParserService = javaParserService;
    }

    @Override
    public LanguageType getLanguage() {
        return LanguageType.JAVA;
    }

    @Override
    public boolean supports(ProjectProfile profile) {
        return profile != null && profile.hasLanguage(LanguageType.JAVA);
    }

    @Override
    public SourceIndex analyze(ProjectProfile profile, Path workspaceRoot) {
        log.info("Running JavaLanguageAnalyzer on {}", workspaceRoot);
        com.bugai.codeanalysis.RepositoryIndex javaRepoIndex;
        try {
            javaRepoIndex = javaParserService.buildRepositoryIndex(workspaceRoot);
        } catch (Exception e) {
            log.error("Failed to parse Java workspace: {}", e.getMessage(), e);
            return SourceIndex.builder()
                    .repositoryRoot(workspaceRoot)
                    .projectRoot(workspaceRoot)
                    .projectProfile(profile)
                    .sourceFiles(List.of())
                    .build();
        }

        List<SourceFile> sourceFiles = new ArrayList<>();
        if (javaRepoIndex.getClasses() != null) {
            for (ClassInfo ci : javaRepoIndex.getClasses()) {
                List<SourceSymbol> symbols = new ArrayList<>();
                symbols.add(SourceSymbol.builder()
                        .name(ci.getClassName())
                        .fullyQualifiedName(ci.getFullyQualifiedName())
                        .kind(SourceSymbol.SymbolKind.CLASS)
                        .build());

                Path absPath = workspaceRoot.resolve(ci.getRelativePath());

                SourceFile sf = SourceFile.builder()
                        .relativePath(ci.getRelativePath())
                        .absolutePath(absPath)
                        .language(LanguageType.JAVA)
                        .moduleOrPackageName(ci.getPackageName())
                        .content(ci.getFullContent())
                        .isTestCode(ci.isTestClass())
                        .symbols(symbols)
                        .imports(ci.getImports() != null ? ci.getImports() : List.of())
                        .build();

                sourceFiles.add(sf);
            }
        }

        return SourceIndex.builder()
                .repositoryRoot(workspaceRoot)
                .projectRoot(javaRepoIndex.getProjectRoot())
                .projectProfile(profile)
                .sourceFiles(sourceFiles)
                .symbolToRelativePath(javaRepoIndex.getFqcnToRelativePath())
                .parseErrors(javaRepoIndex.getParseErrors())
                .build();
    }

    @Override
    public List<SourceFile> findRelevantFiles(ProjectProfile profile, String bugTitle, String bugDescription, String stackTrace, SourceIndex index) {
        if (index == null || index.getSourceFiles() == null) return List.of();
        // Return production Java source files
        return index.getSourceFiles().stream()
                .filter(sf -> sf.getLanguage() == LanguageType.JAVA && !sf.isTestCode())
                .limit(15)
                .toList();
    }
}
