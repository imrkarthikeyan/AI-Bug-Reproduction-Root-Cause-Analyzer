package com.bugai.codeanalysis.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ClassInfo {
    private String packageName;
    private String className;
    private String relativePath;
    private List<String> imports;
    private List<String> fields;
    private List<MethodInfo> methods;
    private String fullContent;

    public String getFullyQualifiedName() {
        if (packageName == null || packageName.isBlank()) {
            return className;
        }
        return packageName + "." + className;
    }

    public boolean isTestClass() {
        if (relativePath != null && (relativePath.contains("src/test/") || relativePath.contains("src\\test\\"))) {
            return true;
        }
        return className != null && (className.endsWith("Test") || className.endsWith("Tests") || className.endsWith("TestCase"));
    }
}
