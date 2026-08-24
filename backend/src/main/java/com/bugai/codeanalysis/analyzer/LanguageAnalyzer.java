package com.bugai.codeanalysis.analyzer;

import com.bugai.codeanalysis.model.LanguageType;
import com.bugai.codeanalysis.model.ProjectProfile;
import com.bugai.codeanalysis.model.SourceFile;
import com.bugai.codeanalysis.model.SourceIndex;

import java.nio.file.Path;
import java.util.List;

public interface LanguageAnalyzer {
    LanguageType getLanguage();
    boolean supports(ProjectProfile profile);
    SourceIndex analyze(ProjectProfile profile, Path workspaceRoot);
    List<SourceFile> findRelevantFiles(ProjectProfile profile, String bugTitle, String bugDescription, String stackTrace, SourceIndex index);
}
