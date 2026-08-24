# BugAI Platform — AI Bug Reproduction & Root Cause Analyzer

[![Java 21](https://img.shields.io/badge/Java-21-orange.svg)](https://jdk.java.net/21/)
[![Spring Boot 3](https://img.shields.io/badge/Spring%20Boot-3.3.2-brightgreen.svg)](https://spring.io/projects/spring-boot)
[![PostgreSQL](https://img.shields.io/badge/PostgreSQL-16-blue.svg)](https://www.postgresql.org/)
[![Google Gemini API](https://img.shields.io/badge/Google%20Gemini-Structured%20Output-purple.svg)](https://ai.google.dev/)
[![Docker](https://img.shields.io/badge/Docker-Sandbox%20Execution-blue.svg)](https://www.docker.com/)

An AI-powered developer debugging platform designed to autonomously analyze bug reports, parse repository Java source code via JavaParser, generate JUnit 5 reproduction tests, execute tests inside isolated Docker container sandboxes, identify root causes, generate patches, and verify fix zero-regression.

---

## 💡 Core Philosophy

> **"AI proposes. The execution environment proves."**

The platform never blindly trusts generative AI text. Gemini analyzes bug reports and proposes structured hypotheses, JUnit tests, and patches. The Spring Boot backend actually compiles and executes the generated tests and patches inside isolated Docker container sandboxes to empirically prove bug reproduction and patch verification.

---

## 🏗 Architecture & Workflow

```mermaid
flowchart TD
    User([User / React Dashboard]) -->|1. Submit Bug / Demo| Controller[Spring Boot REST Controller]
    Controller -->|2. Async Job| AnalysisJob[Analysis Orchestrator Service]
    AnalysisJob -->|3. Clone Repo| JGit[JGit Service]
    AnalysisJob -->|4. Parse AST| JavaParser[JavaParser Code Intelligence]
    AnalysisJob -->|5. Structured Analysis| Gemini[Gemini GenAI Service]
    Gemini -->|6. JUnit Test Code| TestGen[Test Generation Service]
    TestGen -->|7. Isolated Test Run| Sandbox[Docker Sandbox Execution Engine]
    Sandbox -->|8. Captured Failures| AnalysisJob
    AnalysisJob -->|9. Root Cause & Patch| Gemini
    Gemini -->|10. Patch Proposal| PatchService[Patch Service]
    PatchService -->|11. Apply in Sandbox| Sandbox
    Sandbox -->|12. Verify Test & Regression| Verification[Verification Service]
    Verification -->|13. Final Structured Report| User
```

---

## 🚀 Key Features

- **JavaParser AST Analysis**: Parses repository classes, methods, signatures, imports, and dependencies to narrow down code context for LLM prompts.
- **JGit Repository Cloning**: Clones public GitHub repositories or loads built-in demo repository into isolated workspaces.
- **Gemini Structured Outputs**: Constrains Gemini API responses to valid JSON Schema objects (`BugClassification`, `CodeLocalization`, `GeneratedTest`, `RootCauseAnalysis`, `PatchProposal`, `VerificationReport`).
- **Docker Sandbox Execution**: Compiles and executes Maven unit tests inside isolated Docker containers (`maven:3.9-eclipse-temurin-21`), capturing stdout, stderr, exit code, duration, and stack traces.
- **Automated Bug Reproduction**: Asserts that generated reproduction tests fail on the buggy codebase before proceeding.
- **Automated Patch Verification**: Applies patches line-by-line in a sandbox copy and runs both reproduction tests and the existing regression test suite to ensure 0 regressions.
- **Embedded Transfer Service Demo**: Ships with a built-in Spring Boot demo repository (`backend/demo-repository/`) featuring an entity persistence bug in `TransferService.java`.

---

## 💻 Tech Stack

- **Backend**: Java 21, Spring Boot 3.3.2, Spring Security, JWT, Spring Data JPA, Hibernate, Maven, Lombok
- **Database**: PostgreSQL 16 (H2 in-memory for testing)
- **GenAI**: Google Gemini API (`gemini-1.5-pro` / `gemini-1.5-flash`), JSON Schema Structured Outputs
- **Code Intelligence**: JavaParser 3.26.1, Eclipse JGit 6.9.0
- **Sandbox Execution**: Docker CLI / Containerized execution engine
- **Frontend**: React 18, Vite, Tailwind CSS, Axios, Lucide Icons
- **DevOps**: Docker, Docker Compose, GitHub Actions CI

---

## 🎬 Built-In Transfer Bug Demo Scenario

The application includes an embedded demo repository (`backend/demo-repository/`) simulating a banking transfer service:

- **Scenario**: Transfer ₹5,000 from Account A (₹10,000) to Account B (₹2,000).
- **Expected**:
  - Sender (Account A): ₹10,000 → ₹5,000
  - Receiver (Account B): ₹2,000 → ₹7,000
- **Bug**: `TransferService.transfer()` modifies the sender balance in memory, but only calls `accountRepository.save(receiver)`, omitting `accountRepository.save(sender)`.
- **Workflow Result**:
  1. AI generates `TransferServiceReproTest.java` asserting `sender.getBalance() == 5000.00`.
  2. Test initially **FAILS** (returns 10000.00) → Bug marked as `REPRODUCED`.
  3. AI identifies root cause and generates line patch adding `accountRepository.save(sender);`.
  4. Patch applied in sandbox → Test **PASSES** and 0 regression failures → Status marked as `VERIFIED`.

---

## ⚡ Quick Start & Setup

### Prerequisites
- JDK 21
- Maven 3.9+
- Node.js 20+ & npm
- Docker Desktop (running)

### 1. Environment Variables
Create `.env` in project root:
```env
GEMINI_API_KEY=your_gemini_api_key_here
GEMINI_MODEL=gemini-1.5-pro
DATABASE_URL=jdbc:postgresql://localhost:5432/bugai_db
DATABASE_USERNAME=postgres
DATABASE_PASSWORD=postgres
JWT_SECRET=404E635266556A586E3272357538782F413F4428472B4B6250645367566B5970
```

### 2. Run with Docker Compose
```bash
docker-compose up --build
```
Access dashboard at `http://localhost:3000`.

### 3. Run Locally (Development)
**Backend**:
```bash
cd backend
mvn spring-boot:run
```
**Frontend**:
```bash
cd frontend
npm install
npm run dev
```

---

## 🔐 API Documentation

### Authentication
- `POST /api/auth/register` - Create user account
- `POST /api/auth/login` - Authenticate user & return JWT token

### Repositories
- `GET /api/repositories` - List user repositories
- `POST /api/repositories` - Add GitHub repository
- `POST /api/repositories/demo` - Initialize embedded demo repository

### Bug Reports & Analysis
- `GET /api/bugs` - List user bug reports
- `POST /api/bugs` - Report custom bug
- `POST /api/bugs/demo-transfer` - Pre-fill & create Transfer Service bug
- `POST /api/bugs/{id}/analyze` - Start async analysis job
- `GET /api/bugs/{id}/analysis` - Poll live execution logs & stage progress
- `GET /api/bugs/{id}/report` - Get final structured AI investigation report

---

## 🛡 Security Considerations

- Repository code is executed exclusively inside temporary isolated container sandboxes with timeouts and non-root isolation.
- API keys and JWT secret keys are never committed or exposed to the frontend browser.
- All user passwords are encrypted using BCrypt.
