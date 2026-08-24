package com.bugai.codeanalysis.analyzer;

import com.bugai.codeanalysis.model.*;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

@Component
@Slf4j
public class GoLanguageAnalyzer implements LanguageAnalyzer {

    private static final Pattern PACKAGE_PATTERN = Pattern.compile("(?m)^\\s*package\\s+([a-zA-Z0-9_]+)");
    private static final Pattern FUNC_PATTERN = Pattern.compile("(?m)^\\s*func\\s+(\\([^)]+\\)\\s+)?([a-zA-Z0-9_]+)\\s*\\(");
    private static final Pattern STRUCT_PATTERN = Pattern.compile("(?m)^\\s*type\\s+([a-zA-Z0-9_]+)\\s+struct\\s*\\{");
    private static final Pattern INTERFACE_PATTERN = Pattern.compile("(?m)^\\s*type\\s+([a-zA-Z0-9_]+)\\s+interface\\s*\\{");

    @Override
    public LanguageType getLanguage() {
        return LanguageType.GO;
    }

    @Override
    public boolean supports(ProjectProfile profile) {
        return profile != null && profile.hasLanguage(LanguageType.GO);
    }

    @Override
    public SourceIndex analyze(ProjectProfile profile, Path workspaceRoot) {
        log.info("Running GoLanguageAnalyzer on {}", workspaceRoot);
        List<SourceFile> sourceFiles = new ArrayList<>();
        Map<String, String> symbolMap = new HashMap<>();

        if (Files.exists(workspaceRoot)) {
            try (Stream<Path> stream = Files.walk(workspaceRoot)) {
                stream.filter(Files::isRegularFile)
                        .filter(p -> p.toString().toLowerCase().endsWith(".go"))
                        .filter(p -> !isIgnored(p))
                        .forEach(p -> {
                            try {
                                String relativePath = workspaceRoot.relativize(p).toString().replace('\\', '/');
                                String content = Files.readString(p);
                                boolean isTest = relativePath.endsWith("_test.go");

                                String pkg = extractPackage(content);
                                List<SourceSymbol> symbols = extractSymbols(content, pkg);

                                for (SourceSymbol sym : symbols) {
                                    symbolMap.put(sym.getFullyQualifiedName(), relativePath);
                                }

                                SourceFile sf = SourceFile.builder()
                                        .relativePath(relativePath)
                                        .absolutePath(p)
                                        .language(LanguageType.GO)
                                        .moduleOrPackageName(pkg)
                                        .content(content)
                                        .isTestCode(isTest)
                                        .symbols(symbols)
                                        .build();

                                sourceFiles.add(sf);
                            } catch (Exception e) {
                                log.warn("Failed to parse Go file {}: {}", p, e.getMessage());
                            }
                        });
            } catch (IOException e) {
                log.warn("Error walking Go workspace: {}", e.getMessage());
            }
        }

        log.info("GoLanguageAnalyzer discovered {} Go files", sourceFiles.size());

        return SourceIndex.builder()
                .repositoryRoot(workspaceRoot)
                .projectRoot(workspaceRoot)
                .projectProfile(profile)
                .sourceFiles(sourceFiles)
                .symbolToRelativePath(symbolMap)
                .build();
    }

    @Override
    public List<SourceFile> findRelevantFiles(ProjectProfile profile, String bugTitle, String bugDescription, String stackTrace, SourceIndex index) {
        if (index == null || index.getSourceFiles() == null) return List.of();
        return index.getSourceFiles().stream()
                .filter(sf -> sf.getLanguage() == LanguageType.GO && !sf.isTestCode())
                .limit(15)
                .toList();
    }

    private String extractPackage(String content) {
        Matcher m = PACKAGE_PATTERN.matcher(content);
        return m.find() ? m.group(1) : "main";
    }

    private List<SourceSymbol> extractSymbols(String content, String pkg) {
        List<SourceSymbol> symbols = new ArrayList<>();
        Matcher structMatcher = STRUCT_PATTERN.matcher(content);
        while (structMatcher.find()) {
            String name = structMatcher.group(1);
            symbols.add(SourceSymbol.builder().name(name).fullyQualifiedName(pkg + "." + name).kind(SourceSymbol.SymbolKind.CLASS).build());
        }
        Matcher ifaceMatcher = INTERFACE_PATTERN.matcher(content);
        while (ifaceMatcher.find()) {
            String name = ifaceMatcher.group(1);
            symbols.add(SourceSymbol.builder().name(name).fullyQualifiedName(pkg + "." + name).kind(SourceSymbol.SymbolKind.INTERFACE).build());
        }
        Matcher funcMatcher = FUNC_PATTERN.matcher(content);
        while (funcMatcher.find()) {
            String name = funcMatcher.group(2);
            symbols.add(SourceSymbol.builder().name(name).fullyQualifiedName(pkg + "." + name).kind(SourceSymbol.SymbolKind.FUNCTION).build());
        }
        return symbols;
    }

    private boolean isIgnored(Path p) {
        String s = p.toString().toLowerCase();
        return s.contains("/.git") || s.contains("\\.git") || s.contains("/vendor") || s.contains("\\vendor");
    }
}
