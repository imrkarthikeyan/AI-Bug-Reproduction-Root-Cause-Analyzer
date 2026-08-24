package com.bugai.codeanalysis.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SourceFile {
    private String relativePath;
    private Path absolutePath;
    private LanguageType language;
    private String moduleOrPackageName;
    private String content;
    private boolean isTestCode;

    @Builder.Default
    private List<SourceSymbol> symbols = new ArrayList<>();

    @Builder.Default
    private List<String> imports = new ArrayList<>();

    @Builder.Default
    private List<String> exports = new ArrayList<>();

    public String getFileName() {
        if (relativePath == null) return "";
        int idx = relativePath.lastIndexOf('/');
        if (idx < 0) idx = relativePath.lastIndexOf('\\');
        return idx >= 0 ? relativePath.substring(idx + 1) : relativePath;
    }
}
