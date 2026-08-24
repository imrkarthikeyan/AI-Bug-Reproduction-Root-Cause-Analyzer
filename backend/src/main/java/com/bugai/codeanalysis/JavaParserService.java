package com.bugai.codeanalysis;

import com.bugai.codeanalysis.dto.ClassInfo;
import com.bugai.codeanalysis.dto.MethodInfo;
import com.github.javaparser.StaticJavaParser;
import com.github.javaparser.ast.CompilationUnit;
import com.github.javaparser.ast.body.FieldDeclaration;
import com.github.javaparser.ast.body.MethodDeclaration;
import com.github.javaparser.ast.body.TypeDeclaration;
import com.github.javaparser.ParserConfiguration;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.file.*;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.*;
import java.util.stream.Collectors;

@Service
@Slf4j
public class JavaParserService {

    @jakarta.annotation.PostConstruct
    public void initDiagnosticMarker() {
        StaticJavaParser.getConfiguration().setLanguageLevel(ParserConfiguration.LanguageLevel.JAVA_21);
        log.info("=========================================================");
        log.info("AI BUG ANALYZER - JAVA ROOT DETECTION V2 (JAVA 21 AST)");
        try {
            log.info("JavaParserService loaded from: {}", JavaParserService.class.getProtectionDomain().getCodeSource().getLocation());
        } catch (Exception ignored) {}
        log.info("=========================================================");
    }

    public RepositoryIndex buildRepositoryIndex(Path workspaceDirectory) throws IOException {
        if (workspaceDirectory == null || !Files.exists(workspaceDirectory)) {
            log.warn("Directory does not exist for analysis: {}", workspaceDirectory);
            return RepositoryIndex.builder()
                    .workspaceRoot(workspaceDirectory)
                    .projectRoot(workspaceDirectory)
                    .build();
        }

        log.info("=== Clone Repository Workspace Diagnostic ===");
        log.info("Workspace root: {}", workspaceDirectory.toAbsolutePath());
        try (var stream = Files.list(workspaceDirectory)) {
            stream.forEach(p -> log.info("  Top-level item: {}", workspaceDirectory.relativize(p)));
        } catch (Exception ignored) {}
        try (var stream = Files.walk(workspaceDirectory)) {
            long totalJavaFiles = stream.filter(p -> p.toString().endsWith(".java")).count();
            log.info("Total Java files found recursively in workspace: {}", totalJavaFiles);
        } catch (Exception ignored) {}

        Path workspaceRoot = workspaceDirectory.toAbsolutePath().normalize();
        Path projectRoot = detectProjectRoot(workspaceRoot);

        List<Path> javaFiles = new ArrayList<>();
        List<ClassInfo> classes = new ArrayList<>();
        Map<String, String> fqcnMap = new HashMap<>();
        Map<String, String> classNameMap = new HashMap<>();
        Map<String, String> fileNameMap = new HashMap<>();
        int parsedCompilationUnits = 0;

        if (Files.exists(projectRoot)) {
            Files.walkFileTree(projectRoot, new SimpleFileVisitor<>() {
                @Override
                public FileVisitResult preVisitDirectory(Path dir, BasicFileAttributes attrs) {
                    if (!dir.equals(projectRoot)) {
                        String dirName = dir.getFileName() != null ? dir.getFileName().toString() : "";
                        if (dirName.equals(".git") || dirName.equals("target") || dirName.equals("build")
                                || dirName.equals("node_modules") || dirName.equals(".idea") || dirName.equals(".gradle")) {
                            return FileVisitResult.SKIP_SUBTREE;
                        }
                    }
                    return FileVisitResult.CONTINUE;
                }

                @Override
                public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) {
                    if (file.toString().endsWith(".java")) {
                        javaFiles.add(file);
                    }
                    return FileVisitResult.CONTINUE;
                }
            });
        }

        List<String> parseErrors = new ArrayList<>();
        Set<String> ambiguousNames = new HashSet<>();
        for (Path file : javaFiles) {
            try {
                List<ClassInfo> fileClasses = parseJavaFileTypes(projectRoot, file);
                if (!fileClasses.isEmpty()) {
                    parsedCompilationUnits++;
                    for (ClassInfo classInfo : fileClasses) {
                        classes.add(classInfo);
                        String relPath = classInfo.getRelativePath();
                        String fqcn = classInfo.getFullyQualifiedName();
                        String className = classInfo.getClassName();
                        String fileName = className + ".java";

                        fqcnMap.put(fqcn, relPath);
                        if (!classNameMap.containsKey(className)) {
                            classNameMap.put(className, relPath);
                        } else if (!relPath.equals(classNameMap.get(className))) {
                            ambiguousNames.add(className);
                        }

                        if (!fileNameMap.containsKey(fileName)) {
                            fileNameMap.put(fileName, relPath);
                        } else if (!relPath.equals(fileNameMap.get(fileName))) {
                            ambiguousNames.add(fileName);
                        }
                    }
                }
            } catch (Exception e) {
                String errorMsg = projectRoot.relativize(file).toString().replace("\\", "/") + ": " + e.getMessage();
                parseErrors.add(errorMsg);
                log.warn("Failed to parse Java file {}: {}", file, e.getMessage());
            }
        }

        // Required diagnostic logging
        log.info("========== Code Intelligence Repository Index ==========");
        log.info("Cloned repository root: {}", workspaceRoot);
        log.info("Detected project root: {}", projectRoot);
        log.info("Number of Java files discovered: {}", javaFiles.size());
        for (Path jf : javaFiles) {
            log.info("  Discovered Java file: {}", projectRoot.relativize(jf).toString().replace("\\", "/"));
        }
        log.info("Number of parsed compilation units: {}", parsedCompilationUnits);
        log.info("Number of discovered classes/types: {}", classes.size());
        for (ClassInfo info : classes) {
            log.info("  Discovered FQCN: {}", info.getFullyQualifiedName());
            log.info("  Class-to-file mapping: {} -> {}", info.getFullyQualifiedName(), info.getRelativePath());
        }
        log.info("=========================================================");

        return RepositoryIndex.builder()
                .workspaceRoot(workspaceRoot)
                .projectRoot(projectRoot)
                .discoveredJavaFilesCount(javaFiles.size())
                .parsedCompilationUnitsCount(parsedCompilationUnits)
                .parseErrors(parseErrors)
                .classes(classes)
                .fqcnToRelativePath(fqcnMap)
                .classNameToRelativePath(classNameMap)
                .fileNameToRelativePath(fileNameMap)
                .ambiguousNames(ambiguousNames)
                .build();
    }

    public Path detectProjectRoot(Path workspaceRoot) {
        if (workspaceRoot == null || !Files.exists(workspaceRoot)) {
            return workspaceRoot;
        }

        Path normalizedWorkspace = workspaceRoot.toAbsolutePath().normalize();
        int rootScore = getProjectMarkerScore(normalizedWorkspace);
        Path bestCandidate = normalizedWorkspace;
        int highestScore = rootScore;

        log.info("--- Project Root Candidate Evaluation under Workspace: {} ---", normalizedWorkspace);
        log.info("Candidate: {} | Score: {} | pom.xml: {} | src/main/java: {}",
                normalizedWorkspace, rootScore, Files.exists(normalizedWorkspace.resolve("pom.xml")), Files.exists(normalizedWorkspace.resolve("src/main/java")));

        try (var stream = Files.walk(normalizedWorkspace, 4)) {
            List<Path> subDirs = stream
                    .filter(Files::isDirectory)
                    .filter(dir -> !dir.equals(normalizedWorkspace))
                    .filter(dir -> {
                        String name = dir.getFileName() != null ? dir.getFileName().toString() : "";
                        return !name.startsWith(".") && !name.equals("target") && !name.equals("build") && !name.equals("node_modules");
                    })
                    .collect(Collectors.toList());

            for (Path dir : subDirs) {
                int score = getProjectMarkerScore(dir);
                log.info("Candidate: {} | Score: {} | pom.xml: {} | src/main/java: {}",
                        dir, score, Files.exists(dir.resolve("pom.xml")), Files.exists(dir.resolve("src/main/java")));
                if (score > highestScore) {
                    highestScore = score;
                    bestCandidate = dir;
                }
            }
        } catch (Exception e) {
            log.warn("Error scanning for nested project root: {}", e.getMessage());
        }

        log.info("SELECTED PROJECT ROOT: {} (Score: {})", bestCandidate, highestScore);
        return bestCandidate;
    }

    private boolean hasProjectMarkers(Path dir) {
        return getProjectMarkerScore(dir) > 0;
    }

    private int getProjectMarkerScore(Path dir) {
        if (dir == null || !Files.exists(dir)) return 0;

        String dirName = dir.getFileName() != null ? dir.getFileName().toString().toLowerCase() : "";
        if (dirName.equals("node_modules") || dirName.equals("frontend") || dirName.equals("client")
                || dirName.equals("ui") || dirName.equals("target") || dirName.equals("build") || dirName.equals("dist")) {
            return 0;
        }

        int score = 0;
        if (Files.exists(dir.resolve("pom.xml"))) score += 10;
        if (Files.exists(dir.resolve("build.gradle")) || Files.exists(dir.resolve("build.gradle.kts"))) score += 10;
        if (Files.exists(dir.resolve("settings.gradle")) || Files.exists(dir.resolve("settings.gradle.kts"))) score += 5;
        if (Files.exists(dir.resolve("src/main/java"))) score += 10;
        else if (Files.exists(dir.resolve("src/main"))) score += 5;
        return score;
    }

    public List<ClassInfo> analyzeRepository(Path repoDirectory) throws IOException {
        return buildRepositoryIndex(repoDirectory).getClasses();
    }

    public List<ClassInfo> parseJavaFileTypes(Path repoBaseDir, Path filePath) throws IOException {
        String content = Files.readString(filePath);
        CompilationUnit cu = StaticJavaParser.parse(content);

        String packageName = cu.getPackageDeclaration().map(p -> p.getName().asString()).orElse("");
        List<String> imports = cu.getImports().stream().map(i -> i.getName().asString()).collect(Collectors.toList());
        String relativePath = repoBaseDir.relativize(filePath).toString().replace("\\", "/");

        @SuppressWarnings("rawtypes")
        List<TypeDeclaration> types = cu.findAll(TypeDeclaration.class);
        if (types.isEmpty()) {
            return Collections.emptyList();
        }

        List<ClassInfo> result = new ArrayList<>();
        for (TypeDeclaration<?> typeDecl : types) {
            String className = typeDecl.getNameAsString();

            List<String> fields = typeDecl.findAll(FieldDeclaration.class).stream()
                    .map(f -> f.toString().trim())
                    .collect(Collectors.toList());

            List<MethodInfo> methods = typeDecl.findAll(MethodDeclaration.class).stream()
                    .map(m -> MethodInfo.of(
                            m.getNameAsString(),
                            m.getTypeAsString(),
                            m.getParameters().stream().map(p -> p.getTypeAsString() + " " + p.getNameAsString()).collect(Collectors.toList()),
                            m.getBegin().map(b -> b.line).orElse(0),
                            m.getEnd().map(e -> e.line).orElse(0),
                            m.toString()
                    ))
                    .collect(Collectors.toList());

            result.add(ClassInfo.builder()
                    .packageName(packageName)
                    .className(className)
                    .relativePath(relativePath)
                    .imports(imports)
                    .fields(fields)
                    .methods(methods)
                    .fullContent(content)
                    .build());
        }

        return result;
    }

    public ClassInfo parseJavaFile(Path repoBaseDir, Path filePath) throws IOException {
        List<ClassInfo> list = parseJavaFileTypes(repoBaseDir, filePath);
        return list.isEmpty() ? null : list.get(0);
    }

    public List<ClassInfo> findRelevantClasses(List<ClassInfo> allClasses, String bugTitle, String bugDescription, String stackTrace) {
        if (allClasses == null || allClasses.isEmpty()) {
            return Collections.emptyList();
        }

        String query = ((bugTitle != null ? bugTitle : "") + " "
                + (bugDescription != null ? bugDescription : "") + " "
                + (stackTrace != null ? stackTrace : "")).toLowerCase();

        List<String> keywords = Arrays.stream(query.split("[^a-zA-Z0-9]+"))
                .filter(w -> w.length() > 2)
                .map(String::toLowerCase)
                .distinct()
                .collect(Collectors.toList());

        List<ClassInfo> prodClasses = allClasses.stream()
                .filter(c -> !c.isTestClass())
                .collect(Collectors.toList());

        Map<ClassInfo, Integer> scoreMap = new HashMap<>();
        for (ClassInfo c : prodClasses) {
            int score = 0;
            String cName = c.getClassName().toLowerCase();
            String pName = c.getPackageName().toLowerCase();
            String relPath = c.getRelativePath().toLowerCase();

            for (String kw : keywords) {
                if (cName.contains(kw)) score += 10;
                if (relPath.contains(kw)) score += 5;
                if (pName.contains(kw)) score += 3;
                if (c.getMethods().stream().anyMatch(m -> m.getName().toLowerCase().contains(kw))) score += 2;
            }
            if (score > 0) {
                scoreMap.put(c, score);
            }
        }

        if (!scoreMap.isEmpty()) {
            return scoreMap.entrySet().stream()
                    .sorted((e1, e2) -> Integer.compare(e2.getValue(), e1.getValue()))
                    .map(Map.Entry::getKey)
                    .collect(Collectors.toList());
        }

        if (!prodClasses.isEmpty()) {
            return prodClasses;
        }

        return allClasses;
    }
}
