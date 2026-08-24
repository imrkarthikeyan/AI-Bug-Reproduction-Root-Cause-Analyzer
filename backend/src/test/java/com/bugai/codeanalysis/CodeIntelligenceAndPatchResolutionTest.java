package com.bugai.codeanalysis;

import com.bugai.codeanalysis.dto.ClassInfo;
import com.bugai.patch.PatchService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

public class CodeIntelligenceAndPatchResolutionTest {

    private JavaParserService javaParserService;
    private PatchService patchService;

    @BeforeEach
    void setUp() {
        javaParserService = new JavaParserService();
        patchService = new PatchService(null, null);
    }

    @Test
    void test1_NormalMavenProject(@TempDir Path tempDir) throws IOException {
        Path projectDir = tempDir.resolve("my-maven-project");
        Path src = projectDir.resolve(Paths.get("src", "main", "java", "com", "example", "demo", "service"));
        Files.createDirectories(src);

        Files.writeString(projectDir.resolve("pom.xml"), "<project></project>");
        Path javaFile = src.resolve("TransferService.java");
        Files.writeString(javaFile, "package com.example.demo.service;\npublic class TransferService {}");

        RepositoryIndex index = javaParserService.buildRepositoryIndex(projectDir);

        assertNotNull(index);
        assertEquals(1, index.getClasses().size());
        ClassInfo classInfo = index.getClasses().get(0);
        assertEquals("TransferService", classInfo.getClassName());
        assertEquals("com.example.demo.service", classInfo.getPackageName());
        assertEquals("com.example.demo.service.TransferService", classInfo.getFullyQualifiedName());
        assertEquals("src/main/java/com/example/demo/service/TransferService.java", classInfo.getRelativePath());
    }

    @Test
    void test2_NestedRepositoryRoot(@TempDir Path tempDir) throws IOException {
        Path workspace = tempDir.resolve("workspace");
        Path clonedRepo = workspace.resolve("cloned-repository");
        Path mainSrc = clonedRepo.resolve(Paths.get("src", "main", "java", "com", "app"));
        Files.createDirectories(mainSrc);

        Files.writeString(clonedRepo.resolve("pom.xml"), "<project></project>");
        Files.writeString(mainSrc.resolve("AppService.java"), "package com.app; public class AppService {}");

        Path detectedRoot = javaParserService.detectProjectRoot(workspace);
        assertEquals(clonedRepo.toAbsolutePath().normalize(), detectedRoot.toAbsolutePath().normalize());

        RepositoryIndex index = javaParserService.buildRepositoryIndex(workspace);
        assertEquals(1, index.getClasses().size());
        assertEquals("com.app.AppService", index.getClasses().get(0).getFullyQualifiedName());
    }

    @Test
    void test3_NonStandardJavaSourceDirectory(@TempDir Path tempDir) throws IOException {
        Path projectDir = tempDir.resolve("custom-project");
        Path customSrc = projectDir.resolve(Paths.get("app", "custom-sources", "com", "custom"));
        Files.createDirectories(customSrc);

        Files.writeString(projectDir.resolve("build.gradle"), "// gradle");
        Files.writeString(customSrc.resolve("CustomService.java"), "package com.custom; public class CustomService {}");

        RepositoryIndex index = javaParserService.buildRepositoryIndex(projectDir);
        assertEquals(1, index.getClasses().size());
        assertEquals("com.custom.CustomService", index.getClasses().get(0).getFullyQualifiedName());
        assertEquals("app/custom-sources/com/custom/CustomService.java", index.getClasses().get(0).getRelativePath());
    }

    @Test
    void test4_MultipleClassesEnumsAndRecordsInSingleFile(@TempDir Path tempDir) throws IOException {
        Path projectDir = tempDir.resolve("multi-type-project");
        Path src = projectDir.resolve(Paths.get("src", "main", "java", "com", "multi"));
        Files.createDirectories(src);

        Files.writeString(projectDir.resolve("pom.xml"), "<project></project>");
        String multiCode = """
                package com.multi;

                public class MainClass {}
                class SecondaryClass {}
                enum Status { ACTIVE, INACTIVE }
                record TransferRecord(Long id, String name) {}
                """;
        Files.writeString(src.resolve("MultiTypes.java"), multiCode);

        RepositoryIndex index = javaParserService.buildRepositoryIndex(projectDir);
        assertEquals(4, index.getClasses().size());

        List<String> fqcns = index.getClasses().stream().map(ClassInfo::getFullyQualifiedName).toList();
        assertTrue(fqcns.contains("com.multi.MainClass"));
        assertTrue(fqcns.contains("com.multi.SecondaryClass"));
        assertTrue(fqcns.contains("com.multi.Status"));
        assertTrue(fqcns.contains("com.multi.TransferRecord"));
    }

    @Test
    void test5_MissingPatchTarget(@TempDir Path tempDir) throws IOException {
        Path workspace = tempDir.resolve("workspace-job");
        Path src = workspace.resolve(Paths.get("src", "main", "java", "com", "example", "service"));
        Files.createDirectories(src);

        Files.writeString(src.resolve("UserService.java"), "package com.example.service; public class UserService {}");
        RepositoryIndex index = javaParserService.buildRepositoryIndex(workspace);

        IOException ex = assertThrows(IOException.class, () -> patchService.resolvePatchTarget(index, "src/main/java/com/example/demo/service/DoesNotExist.java"));
        assertTrue(ex.getMessage().contains("Patch target file not found or unresolvable"));
        assertTrue(ex.getMessage().contains("DoesNotExist.java"));
    }

    @Test
    void test6_PathTraversal(@TempDir Path tempDir) throws IOException {
        Path workspace = tempDir.resolve("workspace-job");
        Files.createDirectories(workspace);

        RepositoryIndex index = RepositoryIndex.builder()
                .workspaceRoot(workspace)
                .projectRoot(workspace)
                .build();

        assertThrows(IOException.class, () -> patchService.resolvePatchTarget(index, "../../pom.xml"));
        assertThrows(IOException.class, () -> patchService.resolvePatchTarget(index, "src/../../outside.txt"));
    }

    @Test
    void test7_AbsolutePathOutsideRepository(@TempDir Path tempDir) throws IOException {
        Path workspace = tempDir.resolve("workspace-job");
        Files.createDirectories(workspace);

        RepositoryIndex index = RepositoryIndex.builder()
                .workspaceRoot(workspace)
                .projectRoot(workspace)
                .build();

        Path secretFile = tempDir.resolve("secret.txt");
        Files.writeString(secretFile, "sensitive data");

        assertThrows(IOException.class, () -> patchService.resolvePatchTarget(index, secretFile.toAbsolutePath().toString()));
    }

    @Test
    void test8_FqcnResolution(@TempDir Path tempDir) throws IOException {
        Path workspace = tempDir.resolve("workspace-job");
        Path src = workspace.resolve(Paths.get("src", "main", "java", "com", "example", "service"));
        Files.createDirectories(src);

        Path file = src.resolve("TransferService.java");
        Files.writeString(file, "package com.example.service; public class TransferService {}");

        RepositoryIndex index = javaParserService.buildRepositoryIndex(workspace);

        Path resolved = patchService.resolvePatchTarget(index, "com.example.service.TransferService");
        assertEquals(file.toAbsolutePath().normalize(), resolved.toAbsolutePath().normalize());
    }

    @Test
    void test9_ZeroClassRepository(@TempDir Path tempDir) throws IOException {
        Path workspace = tempDir.resolve("empty-project");
        Files.createDirectories(workspace);

        RepositoryIndex index = javaParserService.buildRepositoryIndex(workspace);
        assertEquals(0, index.getClasses().size());
    }

    @Test
    void test10_VoiceBridgeMonorepoStructureFixture(@TempDir Path tempDir) throws IOException {
        Path workspace = tempDir.resolve("voicebridge-monorepo");
        Files.createDirectories(workspace.resolve(".git"));
        Files.writeString(workspace.resolve("docker-compose.yml"), "version: '3.8'");

        Path backend = workspace.resolve("backend");
        Path backendSrc = backend.resolve(Paths.get("src", "main", "java", "com", "voicebridge", "websocket"));
        Files.createDirectories(backendSrc);
        Files.writeString(backend.resolve("pom.xml"), "<project></project>");

        Files.writeString(backendSrc.resolve("MeetingEventPublisher.java"), """
                package com.voicebridge.websocket;
                public class MeetingEventPublisher {}
                """);

        Path detectedRoot = javaParserService.detectProjectRoot(workspace);
        assertEquals(backend.toAbsolutePath().normalize(), detectedRoot.toAbsolutePath().normalize());

        RepositoryIndex index = javaParserService.buildRepositoryIndex(workspace);
        assertEquals(1, index.getClasses().size());
        assertEquals("com.voicebridge.websocket.MeetingEventPublisher", index.getClasses().get(0).getFullyQualifiedName());
    }

    @Test
    void test11_VoiceBridgeRealRepositoryIfPresent() throws IOException {
        Path voiceBridgePath = Paths.get("scratch", "voicebridge-inspect");
        if (Files.exists(voiceBridgePath)) {
            RepositoryIndex index = javaParserService.buildRepositoryIndex(voiceBridgePath);
            assertTrue(index.getClasses().size() > 0, "Should discover Java classes in VoiceBridge");
        }
    }
}
