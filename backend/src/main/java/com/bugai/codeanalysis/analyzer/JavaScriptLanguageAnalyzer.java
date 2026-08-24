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
public class JavaScriptLanguageAnalyzer implements LanguageAnalyzer {

    private static final Pattern FUNC_PATTERN = Pattern.compile("(?m)^\\s*(export\\s+)?(async\\s+)?function\\s+([a-zA-Z0-9_]+)\\s*\\(");
    private static final Pattern CONST_FUNC_PATTERN = Pattern.compile("(?m)^\\s*(export\\s+)?const\\s+([a-zA-Z0-9_]+)\\s*=\\s*(\\(|async)");
    private static final Pattern IMPORT_PATTERN = Pattern.compile("(?m)^\\s*import\\s+.*?from\\s+['\"]([^'\"]+)['\"]");

    @Override
    public LanguageType getLanguage() {
        return LanguageType.JAVASCRIPT;
    }

    @Override
    public boolean supports(ProjectProfile profile) {
        return profile != null && profile.hasLanguage(LanguageType.JAVASCRIPT);
    }

    @Override
    public SourceIndex analyze(ProjectProfile profile, Path workspaceRoot) {
        log.info("Running JavaScriptLanguageAnalyzer on {}", workspaceRoot);
        List<SourceFile> sourceFiles = new ArrayList<>();
        Map<String, String> symbolMap = new HashMap<>();

        if (Files.exists(workspaceRoot)) {
            try (Stream<Path> stream = Files.walk(workspaceRoot)) {
                stream.filter(Files::isRegularFile)
                        .filter(p -> {
                            String fname = p.getFileName().toString().toLowerCase();
                            return fname.endsWith(".js") || fname.endsWith(".jsx");
                        })
                        .filter(p -> !isIgnored(p))
                        .forEach(p -> {
                            try {
                                String relativePath = workspaceRoot.relativize(p).toString().replace('\\', '/');
                                String content = Files.readString(p);
                                boolean isTest = relativePath.contains("__tests__") || relativePath.contains(".test.") || relativePath.contains(".spec.");

                                List<SourceSymbol> symbols = extractSymbols(content);
                                List<String> imports = extractImports(content);

                                for (SourceSymbol sym : symbols) {
                                    symbolMap.put(sym.getFullyQualifiedName(), relativePath);
                                }

                                SourceFile sf = SourceFile.builder()
                                        .relativePath(relativePath)
                                        .absolutePath(p)
                                        .language(LanguageType.JAVASCRIPT)
                                        .moduleOrPackageName(relativePath)
                                        .content(content)
                                        .isTestCode(isTest)
                                        .symbols(symbols)
                                        .imports(imports)
                                        .build();

                                sourceFiles.add(sf);
                            } catch (Exception e) {
                                log.warn("Failed to parse JavaScript file {}: {}", p, e.getMessage());
                            }
                        });
            } catch (IOException e) {
                log.warn("Error walking JavaScript workspace: {}", e.getMessage());
            }
        }

        log.info("JavaScriptLanguageAnalyzer discovered {} JS/JSX files", sourceFiles.size());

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
        String query = (bugTitle + " " + bugDescription + " " + stackTrace).toLowerCase();

        return index.getSourceFiles().stream()
                .filter(sf -> sf.getLanguage() == LanguageType.JAVASCRIPT && !sf.isTestCode())
                .sorted((a, b) -> Integer.compare(scoreJsFile(b, query), scoreJsFile(a, query)))
                .limit(15)
                .toList();
    }

    private int scoreJsFile(SourceFile sf, String query) {
        int score = 0;
        String path = sf.getRelativePath().toLowerCase();
        String content = sf.getContent().toLowerCase();

        if (query.contains("websocket") || query.contains("socket")) {
            if (path.contains("websocket") || path.contains("usewebsocket") || content.contains("new websocket")) score += 20;
        }
        if (query.contains("api") || query.contains("http")) {
            if (path.contains("api") || path.contains("service")) score += 10;
        }
        return score;
    }

    private List<SourceSymbol> extractSymbols(String content) {
        List<SourceSymbol> symbols = new ArrayList<>();
        Matcher m1 = FUNC_PATTERN.matcher(content);
        while (m1.find()) {
            String name = m1.group(3);
            symbols.add(SourceSymbol.builder()
                    .name(name)
                    .fullyQualifiedName(name)
                    .kind(name.startsWith("use") ? SourceSymbol.SymbolKind.FUNCTION : SourceSymbol.SymbolKind.FUNCTION)
                    .build());
        }

        Matcher m2 = CONST_FUNC_PATTERN.matcher(content);
        while (m2.find()) {
            String name = m2.group(2);
            symbols.add(SourceSymbol.builder()
                    .name(name)
                    .fullyQualifiedName(name)
                    .kind(SourceSymbol.SymbolKind.FUNCTION)
                    .build());
        }
        return symbols;
    }

    private List<String> extractImports(String content) {
        List<String> imports = new ArrayList<>();
        Matcher m = IMPORT_PATTERN.matcher(content);
        while (m.find()) {
            imports.add(m.group(1));
        }
        return imports;
    }

    private boolean isIgnored(Path p) {
        String s = p.toString().toLowerCase();
        return s.contains("/.git") || s.contains("\\.git")
                || s.contains("/node_modules") || s.contains("\\node_modules")
                || s.contains("/dist") || s.contains("\\dist")
                || s.contains("/build") || s.contains("\\build");
    }
}
