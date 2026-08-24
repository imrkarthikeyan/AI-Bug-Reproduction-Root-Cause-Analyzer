package com.bugai.codeanalysis.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.nio.file.Path;
import java.util.*;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SourceIndex {
    private Path repositoryRoot;
    private Path projectRoot;
    private ProjectProfile projectProfile;

    @Builder.Default
    private List<SourceFile> sourceFiles = new ArrayList<>();

    @Builder.Default
    private Map<String, String> symbolToRelativePath = new HashMap<>();

    @Builder.Default
    private List<String> parseErrors = new ArrayList<>();

    public long getFileCountForLanguage(LanguageType lang) {
        return sourceFiles.stream().filter(f -> f.getLanguage() == lang).count();
    }

    public List<SourceFile> getProductionFiles() {
        return sourceFiles.stream().filter(f -> !f.isTestCode()).toList();
    }

    public List<SourceFile> getTestFiles() {
        return sourceFiles.stream().filter(SourceFile::isTestCode).toList();
    }
}
