package com.bugai.codeanalysis.analyzer;

import com.bugai.codeanalysis.JavaParserService;
import com.bugai.codeanalysis.model.LanguageType;
import com.bugai.codeanalysis.model.ProjectProfile;
import com.bugai.codeanalysis.model.SourceIndex;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class MultiLanguageASTTest {

    private final JavaParserService javaParserService = new JavaParserService();

    @Test
    void testPythonSymbolAnalysis(@TempDir Path tempDir) throws IOException {
        Path pyFile = tempDir.resolve("gateway.py");
        String pyCode = """
                from fastapi import FastAPI, WebSocket
                
                app = FastAPI()
                
                class ConnectionManager:
                    def __init__(self):
                        self.active_connections = []
                        
                @app.websocket("/ws/{meeting_id}")
                async def websocket_endpoint(websocket: WebSocket):
                    await websocket.accept()
                """;
        Files.writeString(pyFile, pyCode);

        PythonLanguageAnalyzer analyzer = new PythonLanguageAnalyzer();
        ProjectProfile profile = ProjectProfile.builder()
                .primaryLanguage(LanguageType.PYTHON)
                .detectedLanguages(java.util.Set.of(LanguageType.PYTHON))
                .build();

        SourceIndex index = analyzer.analyze(profile, tempDir);

        assertEquals(1, index.getSourceFiles().size());
        assertEquals(LanguageType.PYTHON, index.getSourceFiles().get(0).getLanguage());
        assertFalse(index.getSourceFiles().get(0).getSymbols().isEmpty());
    }

    @Test
    void testJavaScriptSymbolAnalysis(@TempDir Path tempDir) throws IOException {
        Path jsFile = tempDir.resolve("useWebSocket.js");
        String jsCode = """
                import { useEffect } from 'react';
                
                export function useWebSocket(url) {
                    useEffect(() => {
                        const ws = new WebSocket(url);
                    }, [url]);
                }
                """;
        Files.writeString(jsFile, jsCode);

        JavaScriptLanguageAnalyzer analyzer = new JavaScriptLanguageAnalyzer();
        ProjectProfile profile = ProjectProfile.builder()
                .primaryLanguage(LanguageType.JAVASCRIPT)
                .detectedLanguages(java.util.Set.of(LanguageType.JAVASCRIPT))
                .build();

        SourceIndex index = analyzer.analyze(profile, tempDir);

        assertEquals(1, index.getSourceFiles().size());
        assertEquals(LanguageType.JAVASCRIPT, index.getSourceFiles().get(0).getLanguage());
        assertTrue(index.getSourceFiles().get(0).getSymbols().stream().anyMatch(s -> s.getName().equals("useWebSocket")));
    }

    @Test
    void testGoSymbolAnalysis(@TempDir Path tempDir) throws IOException {
        Path goFile = tempDir.resolve("server.go");
        String goCode = """
                package main
                
                import "net/http"
                
                type Server struct {
                    Port int
                }
                
                func StartServer() {
                    http.ListenAndServe(":8080", nil)
                }
                """;
        Files.writeString(goFile, goCode);

        GoLanguageAnalyzer analyzer = new GoLanguageAnalyzer();
        ProjectProfile profile = ProjectProfile.builder()
                .primaryLanguage(LanguageType.GO)
                .detectedLanguages(java.util.Set.of(LanguageType.GO))
                .build();

        SourceIndex index = analyzer.analyze(profile, tempDir);

        assertEquals(1, index.getSourceFiles().size());
        assertEquals(LanguageType.GO, index.getSourceFiles().get(0).getLanguage());
        assertTrue(index.getSourceFiles().get(0).getSymbols().stream().anyMatch(s -> s.getName().equals("Server")));
    }

    @Test
    void testCompositeMultiLanguageAnalysis(@TempDir Path tempDir) throws IOException {
        // Python File
        Files.writeString(tempDir.resolve("main.py"), "def run(): pass");
        // JS File
        Files.writeString(tempDir.resolve("app.js"), "function App() {}");

        CompositeLanguageAnalyzer composite = new CompositeLanguageAnalyzer(List.of(
                new JavaLanguageAnalyzer(javaParserService),
                new PythonLanguageAnalyzer(),
                new JavaScriptLanguageAnalyzer(),
                new TypeScriptLanguageAnalyzer(),
                new GoLanguageAnalyzer()
        ));

        ProjectProfile profile = ProjectProfile.builder()
                .primaryLanguage(LanguageType.PYTHON)
                .detectedLanguages(java.util.Set.of(LanguageType.PYTHON, LanguageType.JAVASCRIPT))
                .build();

        SourceIndex index = composite.analyzeProject(profile, tempDir);

        assertEquals(2, index.getSourceFiles().size());
        assertEquals(1, index.getFileCountForLanguage(LanguageType.PYTHON));
        assertEquals(1, index.getFileCountForLanguage(LanguageType.JAVASCRIPT));
    }
}
