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
public class TypeScriptLanguageAnalyzer implements LanguageAnalyzer {

    private static final Pattern INTERFACE_PATTERN = Pattern.compile("(?m)^\\s*(export\\s+)?interface\\s+([a-zA-Z0-9_]+)");
    private static final Pattern TYPE_PATTERN = Pattern.compile("(?m)^\\s*(export\\s+)?type\\s+([a-zA-Z0-9_]+)");
    private static final Pattern CLASS_PATTERN = Pattern.compile("(?m)^\\s*(export\\s+)?class\\s+([a-zA-Z0-9_]+)");
    private static final Pattern FUNC_PATTERN = Pattern.compile("(?m)^\\s*(export\\s+)?(async\\s+)?function\\s+([a-zA-Z0-9_]+)");

    @Override
    public LanguageType getLanguage() {
        return LanguageType.TYPESCRIPT;
    }

    @Override
    public boolean supports(ProjectProfile profile) {
        return profile != null && profile.hasLanguage(LanguageType.TYPESCRIPT);
    }

    @Override
    public SourceIndex analyze(ProjectProfile profile, Path workspaceRoot) {
        log.info("Running TypeScriptLanguageAnalyzer on {}", workspaceRoot);
        List<SourceFile> sourceFiles = new ArrayList<>();
        Map<String, String> symbolMap = new HashMap<>();

        if (Files.exists(workspaceRoot)) {
            try (Stream<Path> stream = Files.walk(workspaceRoot)) {
                stream.filter(Files::isRegularFile)
                        .filter(p -> {
                            String fname = p.getFileName().toString().toLowerCase();
                            return fname.endsWith(".ts") || fname.endsWith(".tsx");
                        })
                        .filter(p -> !isIgnored(p))
                        .forEach(p -> {
                            try {
                                String relativePath = workspaceRoot.relativize(p).toString().replace('\\', '/');
                                String content = Files.readString(p);
                                boolean isTest = relativePath.contains("__tests__") || relativePath.contains(".test.") || relativePath.contains(".spec.");

                                List<SourceSymbol> symbols = extractSymbols(content);

                                for (SourceSymbol sym : symbols) {
                                    symbolMap.put(sym.getFullyQualifiedName(), relativePath);
                                }

                                SourceFile sf = SourceFile.builder()
                                        .relativePath(relativePath)
                                        .absolutePath(p)
                                        .language(LanguageType.TYPESCRIPT)
                                        .moduleOrPackageName(relativePath)
                                        .content(content)
                                        .isTestCode(isTest)
                                        .symbols(symbols)
                                        .build();

                                sourceFiles.add(sf);
                            } catch (Exception e) {
                                log.warn("Failed to parse TypeScript file {}: {}", p, e.getMessage());
                            }
                        });
            } catch (IOException e) {
                log.warn("Error walking TypeScript workspace: {}", e.getMessage());
            }
        }

        log.info("TypeScriptLanguageAnalyzer discovered {} TS/TSX files", sourceFiles.size());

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
                .filter(sf -> sf.getLanguage() == LanguageType.TYPESCRIPT && !sf.isTestCode())
                .limit(15)
                .toList();
    }

    private List<SourceSymbol> extractSymbols(String content) {
        List<SourceSymbol> symbols = new ArrayList<>();
        Matcher m1 = INTERFACE_PATTERN.matcher(content);
        while (m1.find()) {
            symbols.add(SourceSymbol.builder().name(m1.group(2)).fullyQualifiedName(m1.group(2)).kind(SourceSymbol.SymbolKind.INTERFACE).build());
        }
        Matcher m2 = TYPE_PATTERN.matcher(content);
        while (m2.find()) {
            symbols.add(SourceSymbol.builder().name(m2.group(2)).fullyQualifiedName(m2.group(2)).kind(SourceSymbol.SymbolKind.TYPE_ALIAS).build());
        }
        Matcher m3 = CLASS_PATTERN.matcher(content);
        while (m3.find()) {
            symbols.add(SourceSymbol.builder().name(m3.group(2)).fullyQualifiedName(m3.group(2)).kind(SourceSymbol.SymbolKind.CLASS).build());
        }
        Matcher m4 = FUNC_PATTERN.matcher(content);
        while (m4.find()) {
            symbols.add(SourceSymbol.builder().name(m4.group(3)).fullyQualifiedName(m4.group(3)).kind(SourceSymbol.SymbolKind.FUNCTION).build());
        }
        return symbols;
    }

    private boolean isIgnored(Path p) {
        String s = p.toString().toLowerCase();
        return s.contains("/.git") || s.contains("\\.git")
                || s.contains("/node_modules") || s.contains("\\node_modules")
                || s.contains("/dist") || s.contains("\\dist")
                || s.contains("/build") || s.contains("\\build");
    }
}
