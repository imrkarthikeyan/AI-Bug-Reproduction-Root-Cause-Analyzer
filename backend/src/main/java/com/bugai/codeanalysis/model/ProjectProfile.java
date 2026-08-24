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
public class ProjectProfile {
    private Path repositoryRoot;
    private Path projectRoot;
    private LanguageType primaryLanguage;
    
    @Builder.Default
    private Set<LanguageType> detectedLanguages = new HashSet<>();

    private String framework;
    private String buildSystem;
    private String testFramework;
    private String packageManager;

    @Builder.Default
    private List<String> sourceRoots = new ArrayList<>();

    @Builder.Default
    private List<String> testRoots = new ArrayList<>();

    @Builder.Default
    private List<String> buildFiles = new ArrayList<>();

    @Builder.Default
    private Map<LanguageType, Long> languageFileCounts = new EnumMap<>(LanguageType.class);

    private String dockerImage;
    private double confidence;

    public boolean isMultiLanguage() {
        return detectedLanguages != null && detectedLanguages.size() > 1;
    }

    public boolean hasLanguage(LanguageType lang) {
        return detectedLanguages != null && detectedLanguages.contains(lang);
    }
}
