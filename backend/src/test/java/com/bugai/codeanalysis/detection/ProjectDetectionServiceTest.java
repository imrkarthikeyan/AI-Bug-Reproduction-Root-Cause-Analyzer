package com.bugai.codeanalysis.detection;

import com.bugai.codeanalysis.model.LanguageType;
import com.bugai.codeanalysis.model.ProjectProfile;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class ProjectDetectionServiceTest {

    private final ProjectDetectionService detectionService = new ProjectDetectionService();

    @Test
    void testJavaMavenProjectDetection(@TempDir Path tempDir) throws IOException {
        Files.writeString(tempDir.resolve("pom.xml"), "<project></project>");
        Path srcJava = tempDir.resolve("src/main/java/com/example");
        Files.createDirectories(srcJava);
        Files.writeString(srcJava.resolve("App.java"), "package com.example; public class App {}");

        ProjectProfile profile = detectionService.detectProject(tempDir);

        assertEquals(LanguageType.JAVA, profile.getPrimaryLanguage());
        assertTrue(profile.hasLanguage(LanguageType.JAVA));
        assertEquals("Spring Boot", profile.getFramework());
        assertEquals("Maven", profile.getBuildSystem());
        assertEquals("JUnit 5", profile.getTestFramework());
        assertTrue(profile.getConfidence() >= 0.90);
    }

    @Test
    void testPythonFastApiProjectDetection(@TempDir Path tempDir) throws IOException {
        Files.writeString(tempDir.resolve("requirements.txt"), "fastapi==0.110.0\nuvicorn==0.28.0");
        Path appDir = tempDir.resolve("app");
        Files.createDirectories(appDir);
        Files.writeString(appDir.resolve("main.py"), "from fastapi import FastAPI\napp = FastAPI()");

        ProjectProfile profile = detectionService.detectProject(tempDir);

        assertEquals(LanguageType.PYTHON, profile.getPrimaryLanguage());
        assertTrue(profile.hasLanguage(LanguageType.PYTHON));
        assertEquals("FastAPI", profile.getFramework());
        assertEquals("pip", profile.getBuildSystem());
        assertEquals("pytest", profile.getTestFramework());
    }

    @Test
    void testReactJsProjectDetection(@TempDir Path tempDir) throws IOException {
        Files.writeString(tempDir.resolve("package.json"), "{\"dependencies\": {\"react\": \"^18.0.0\"}}");
        Path srcDir = tempDir.resolve("src");
        Files.createDirectories(srcDir);
        Files.writeString(srcDir.resolve("App.jsx"), "export default function App() { return <div>Hello</div> }");

        ProjectProfile profile = detectionService.detectProject(tempDir);

        assertEquals(LanguageType.JAVASCRIPT, profile.getPrimaryLanguage());
        assertTrue(profile.hasLanguage(LanguageType.JAVASCRIPT));
        assertEquals("React", profile.getFramework());
        assertEquals("npm", profile.getBuildSystem());
        assertEquals("Jest", profile.getTestFramework());
    }

    @Test
    void testGoModuleProjectDetection(@TempDir Path tempDir) throws IOException {
        Files.writeString(tempDir.resolve("go.mod"), "module example.com/app\n\ngo 1.22");
        Files.writeString(tempDir.resolve("main.go"), "package main\nimport \"fmt\"\nfunc main() { fmt.Println(\"Hi\") }");

        ProjectProfile profile = detectionService.detectProject(tempDir);

        assertEquals(LanguageType.GO, profile.getPrimaryLanguage());
        assertTrue(profile.hasLanguage(LanguageType.GO));
        assertEquals("Go Modules", profile.getBuildSystem());
        assertEquals("go test", profile.getTestFramework());
    }

    @Test
    void testMultiLanguageMonorepoDetection(@TempDir Path tempDir) throws IOException {
        // Backend: Python FastAPI
        Path backend = tempDir.resolve("backend");
        Files.createDirectories(backend);
        Files.writeString(backend.resolve("requirements.txt"), "fastapi\nuvicorn");
        Path pyApp = backend.resolve("app");
        Files.createDirectories(pyApp);
        Files.writeString(pyApp.resolve("main.py"), "from fastapi import FastAPI\napp = FastAPI()");

        // Frontend: React JS
        Path frontend = tempDir.resolve("frontend");
        Files.createDirectories(frontend);
        Files.writeString(frontend.resolve("package.json"), "{\"dependencies\": {\"react\": \"^18.0.0\"}}");
        Path jsSrc = frontend.resolve("src");
        Files.createDirectories(jsSrc);
        Files.writeString(jsSrc.resolve("App.js"), "export default function App() { return <div>React</div>; }");

        ProjectProfile profile = detectionService.detectProject(tempDir);

        assertTrue(profile.isMultiLanguage());
        assertTrue(profile.hasLanguage(LanguageType.PYTHON));
        assertTrue(profile.hasLanguage(LanguageType.JAVASCRIPT));
    }
}
