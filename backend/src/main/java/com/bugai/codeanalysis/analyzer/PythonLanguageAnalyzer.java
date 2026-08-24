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
public class PythonLanguageAnalyzer implements LanguageAnalyzer {

    private static final Pattern DEF_PATTERN = Pattern.compile("(?m)^\\s*(async\\s+)?def\\s+([a-zA-Z0-9_]+)\\s*\\(");
    private static final Pattern CLASS_PATTERN = Pattern.compile("(?m)^\\s*class\\s+([a-zA-Z0-9_]+)\\s*(\\([^)]*\\))?:");
    private static final Pattern ROUTE_PATTERN = Pattern.compile("(?m)^\\s*@(app|router|api_router)\\.(get|post|put|delete|websocket|on_event)\\s*\\(\\s*[\"']([^\"']+)[\"']");
    private static final Pattern IMPORT_PATTERN = Pattern.compile("(?m)^\\s*(from\\s+[a-zA-Z0-9_.]+\\s+import|import\\s+[a-zA-Z0-9_.,\\s]+)");

    @Override
    public LanguageType getLanguage() {
        return LanguageType.PYTHON;
    }

    @Override
    public boolean supports(ProjectProfile profile) {
        return profile != null && profile.hasLanguage(LanguageType.PYTHON);
    }

    @Override
    public SourceIndex analyze(ProjectProfile profile, Path workspaceRoot) {
        log.info("Running PythonLanguageAnalyzer on {}", workspaceRoot);
        List<SourceFile> sourceFiles = new ArrayList<>();
        Map<String, String> symbolMap = new HashMap<>();

        if (Files.exists(workspaceRoot)) {
            try (Stream<Path> stream = Files.walk(workspaceRoot)) {
                stream.filter(Files::isRegularFile)
                        .filter(p -> p.toString().toLowerCase().endsWith(".py"))
                        .filter(p -> !isIgnored(p))
                        .forEach(p -> {
                            try {
                                String relativePath = workspaceRoot.relativize(p).toString().replace('\\', '/');
                                String content = Files.readString(p);
                                boolean isTest = relativePath.contains("test") || p.getFileName().toString().startsWith("test_");

                                List<SourceSymbol> symbols = extractSymbols(content);
                                List<String> imports = extractImports(content);
                                String moduleName = relativePath.replace('/', '.').replace(".py", "");

                                for (SourceSymbol sym : symbols) {
                                    symbolMap.put(sym.getFullyQualifiedName(), relativePath);
                                }

                                SourceFile sf = SourceFile.builder()
                                        .relativePath(relativePath)
                                        .absolutePath(p)
                                        .language(LanguageType.PYTHON)
                                        .moduleOrPackageName(moduleName)
                                        .content(content)
                                        .isTestCode(isTest)
                                        .symbols(symbols)
                                        .imports(imports)
                                        .build();

                                sourceFiles.add(sf);
                            } catch (Exception e) {
                                log.warn("Failed to parse Python file {}: {}", p, e.getMessage());
                            }
                        });
            } catch (IOException e) {
                log.warn("Error walking Python workspace: {}", e.getMessage());
            }
        }

        log.info("PythonLanguageAnalyzer discovered {} Python files", sourceFiles.size());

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
                .filter(sf -> sf.getLanguage() == LanguageType.PYTHON && !sf.isTestCode())
                .sorted((a, b) -> Integer.compare(scorePythonFile(b, query), scorePythonFile(a, query)))
                .limit(15)
                .toList();
    }

    private int scorePythonFile(SourceFile sf, String query) {
        int score = 0;
        String path = sf.getRelativePath().toLowerCase();
        String name = sf.getFileName().toLowerCase();

        if (query.contains("websocket") || query.contains("socket")) {
            if (path.contains("websocket") || name.contains("gateway") || name.contains("socket")) score += 20;
        }
        if (query.contains("auth") || query.contains("login")) {
            if (path.contains("auth") || name.contains("token")) score += 15;
        }
        if (name.equals("main.py") || name.equals("app.py")) score += 10;

        for (SourceSymbol sym : sf.getSymbols()) {
            if (query.contains(sym.getName().toLowerCase())) {
                score += 5;
            }
        }
        return score;
    }

    private List<SourceSymbol> extractSymbols(String content) {
        List<SourceSymbol> symbols = new ArrayList<>();
        String[] lines = content.split("\r?\n");

        Matcher classMatcher = CLASS_PATTERN.matcher(content);
        while (classMatcher.find()) {
            String className = classMatcher.group(1);
            symbols.add(SourceSymbol.builder()
                    .name(className)
                    .fullyQualifiedName(className)
                    .kind(SourceSymbol.SymbolKind.CLASS)
                    .build());
        }

        Matcher defMatcher = DEF_PATTERN.matcher(content);
        while (defMatcher.find()) {
            String funcName = defMatcher.group(2);
            symbols.add(SourceSymbol.builder()
                    .name(funcName)
                    .fullyQualifiedName(funcName)
                    .kind(SourceSymbol.SymbolKind.FUNCTION)
                    .build());
        }

        Matcher routeMatcher = ROUTE_PATTERN.matcher(content);
        while (routeMatcher.find()) {
            String httpMethod = routeMatcher.group(2).toUpperCase();
            String path = routeMatcher.group(3);
            symbols.add(SourceSymbol.builder()
                    .name(httpMethod + " " + path)
                    .fullyQualifiedName(httpMethod + " " + path)
                    .kind(SourceSymbol.SymbolKind.ENDPOINT)
                    .signature(httpMethod + " " + path)
                    .build());
        }

        return symbols;
    }

    private List<String> extractImports(String content) {
        List<String> imports = new ArrayList<>();
        Matcher m = IMPORT_PATTERN.matcher(content);
        while (m.find()) {
            imports.add(m.group(0).trim());
        }
        return imports;
    }

    private boolean isIgnored(Path p) {
        for (Path segment : p) {
            String name = segment.toString().toLowerCase();
            if (name.equals(".git") || name.equals("node_modules") || name.equals("__pycache__") || name.equals(".venv")) {
                return true;
            }
        }
        return false;
    }
}
