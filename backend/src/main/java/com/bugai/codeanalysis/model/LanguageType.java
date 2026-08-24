package com.bugai.codeanalysis.model;

public enum LanguageType {
    JAVA("Java", ".java"),
    PYTHON("Python", ".py"),
    JAVASCRIPT("JavaScript", ".js"),
    TYPESCRIPT("TypeScript", ".ts"),
    GO("Go", ".go"),
    UNKNOWN("Unknown", "");

    private final String displayName;
    private final String defaultExtension;

    LanguageType(String displayName, String defaultExtension) {
        this.displayName = displayName;
        this.defaultExtension = defaultExtension;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getDefaultExtension() {
        return defaultExtension;
    }
}
