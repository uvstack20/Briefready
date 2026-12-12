# Project Understanding — BriefReady

## Product Summary
BriefReady is a project-request review and brief-generation web application for freelancers and small teams. A user pastes one unstructured client request (from email or chat) and receives an editable draft brief that keeps the original wording visible alongside the review, separates **Confirmed** statements from **Unclear** wording and **Missing** decisions, cites exact substring quotes from the original text, flags vague terms (such as `"modern"` or `"quickly"`), builds a deliverables checklist and brief populated **only** with confirmed details (marking unresolved fields strictly as `"To be confirmed"`), and generates a short, prioritised list of client clarification questions.

## Repository Starting State
This project started from an uninitialized workspace with no pre-existing application source files. Two specification documents guided the bootstrap:
- `BriefReady_Antigravity_Prompt.md` (product specification, architecture rules, REST contract, schema, and testing criteria)
- `BriefReady_Database_Integration_Reference_Guide.pdf` (MySQL + Spring Boot + vanilla JS integration handbook)

Following those specifications, the repository was initialized locally with a Spring Initializr Maven skeleton under `backend/` and planned `frontend/` and `docs/` directories.

## Planned / Initial File Tree
```text
briefready/
├── backend/
│   ├── mvnw, mvnw.cmd, .mvn/
│   ├── pom.xml
│   └── src/
│       ├── main/java/com/briefready/
│       │   └── BriefReadyApplication.java
│       ├── main/resources/
│       │   └── application.properties
│       └── test/java/com/briefready/
├── frontend/
│   ├── index.html
│   ├── css/
│   └── js/
├── docs/
│   ├── PROJECT_UNDERSTANDING.md
│   ├── AUDIT_REPORT.md
│   ├── CLEANUP_PLAN.md
│   ├── ARCHITECTURE.md
│   ├── TESTING.md
│   └── db-setup.sql
├── .env.example
├── .gitignore
└── README.md
```

## Target Data Flow
1. **Frontend (`frontend/`)** — Static HTML5 + CSS3 + vanilla ES module JavaScript served via VS Code Live Server (`http://localhost:5500` / `http://127.0.0.1:5500`). Never connects to MySQL and stores no secrets or API keys.
2. **Backend (`backend/`)** — Spring Boot REST API on `http://localhost:8080/api`, receiving JSON requests via `fetch()`, validating payloads with Bean Validation, running the deterministic rule-based `RequestAnalyzer`, verifying quote offsets with `QuoteLocator`, and persisting via Spring Data JPA.
3. **Database (`briefready_db`)** — MySQL (`utf8mb4` / `utf8mb4_unicode_ci`), schema managed by Flyway (`V1__init_schema.sql`), Hibernate `ddl-auto=validate`.

## What Works vs. What Is Missing (Baseline)
- **Present at bootstrap:** Local Git repository initialized on `main`, Spring Boot Maven wrapper (`mvnw` / `mvnw.cmd`), `pom.xml` with Spring WebMVC, Spring Data JPA, Validation, Actuator, Flyway, and MySQL Connector/J.
- **To be built:** Flyway schema (`V1__init_schema.sql`), JPA entities, repositories, rule-based analysis engine (`RequestAnalyzer` + extractors + `QuoteLocator` + `VagueTermDetector` + `BriefComposer` + `QuestionGenerator`), services, DTOs, REST controllers, `GlobalExceptionHandler`, CORS/Jackson configuration, frontend UI & `api.js` wiring, automated unit/MVC/integration tests, MySQL end-to-end verification, and `README.md`.

## Tech Stack & Versions (Verified Locally)
| Component | Version / Detail |
|---|---|
| Java | OpenJDK 17 (`17.0.20` Homebrew `openjdk@17`) |
| Spring Boot | `4.2.0` (`spring-boot-starter-parent`) |
| Build Tool | Apache Maven `3.10.2` (via `./mvnw`) |
| Persistence | Spring Data JPA / Hibernate + Flyway (`flyway-mysql`) |
| Database | MySQL (`9.6.0` locally via Homebrew; compatible with MySQL 8+) |
| Test Database | H2 (`MODE=MySQL;DATABASE_TO_LOWER=TRUE`) with Flyway |
| Frontend | HTML5, CSS3, Vanilla ES Modules (served on port `5500`) |
| Base Package | `com.briefready` |
