# Implementation Plan: Piranha Server Management UI

**Branch**: `001-piranha-server-management-ui` | **Date**: 2026-03-12 | **Spec**: [spec.md](spec.md)
**Input**: Feature specification from `/specs/001-piranha-server-management-ui/spec.md`

## Summary

A password-protected web-based management console for Piranha Server that allows
administrators to list, start, and stop deployed web applications; view JVM memory
statistics; and deploy or undeploy WAR files without server restart. The UI is
packaged as a standard WAR (`piranha-webapp-server-admin`) deployed at context path
`/piranha-server-admin`. JSP pages serve as the view layer — no additional frontend
framework is needed because Piranha Server already bundles the WaSP JSP engine.
Server interaction is mediated by `MultiPiranha.getInstance()`, a static accessor
added to the existing `MultiPiranha` class that the management WAR consults to
obtain the live `HttpWebApplicationServer` and webapp directory references.

## Technical Context

**Language/Version**: Java 21  
**Primary Dependencies**: `piranha-core-api` (provided), `piranha-multi` (provided),
`jakarta.servlet-api` (provided), `jakarta.servlet.jsp-api` (provided)  
**Storage**: File system — WAR files land in the server's configured `webAppsDir`;
no database or external state store  
**Testing**: JUnit 5 (Jupiter), Maven Surefire (unit), Maven Failsafe (integration
via `*IT.java`)  
**Target Platform**: Java 21 server (Linux / macOS) — Piranha Multi distribution  
**Project Type**: WAR web application deployed inside Piranha Server  
**Performance Goals**: Admin console; low-concurrency (1–5 simultaneous admins);
no throughput target  
**Constraints**: No JavaScript framework, no embedded web server — runs inside
Piranha Server runtime; JSP pages only; Piranha Server API is `provided` scope  
**Scale/Scope**: Single module WAR; 5 JSP views; ~6 servlets; no persistence layer

## Constitution Check

*GATE: Must pass before Phase 0 research. Re-check after Phase 1 design.*

| Principle | Status | Notes |
|-----------|--------|-------|
| I. API-Implementation Separation | PASS | `piranha-core-api` stays untouched; `MultiPiranha` extended with `static getInstance()` in the impl module. WAR depends on API interfaces only. |
| II. Code Quality Standards | PASS | All `.java` files must carry BSD-3-Clause header, full Javadoc, no star imports, 4-space indent, 160-char max line width. |
| III. Testing Discipline | PASS | JUnit 5, real objects only, no mocking frameworks; unit tests in WAR module; integration tests use `HttpClient` + `FreePortFinder`. |
| IV. User Experience Consistency | PASS | Module exposes no builder API — it is a WAR, not a distribution. Piranha config (`PiranhaConfiguration`) is read-only inside the WAR. |
| V. Performance & Concurrency | PASS | `ConcurrentHashMap` already used in `HttpWebApplicationServer`; no new shared mutable state introduced by the WAR. |
| VI. Modular Extension Architecture | PASS | No new extension. WAR is a self-contained application within the existing extension stack. |
| VII. Versioning & Release Cadence | PASS | New module adopts `25.4.0-SNAPSHOT`; `webapp/pom.xml` parent added to root `pom.xml` modules list. |

**Post-Phase-1 re-check**: Required after `data-model.md` and contracts are finalized.

## Project Structure

### Documentation (this feature)

```text
specs/001-piranha-server-management-ui/
├── plan.md              # This file
├── research.md          # Phase 0 output
├── data-model.md        # Phase 1 output
├── quickstart.md        # Phase 1 output
├── contracts/           # Phase 1 output
│   ├── servlet-urls.md
│   └── server-piranha-api.md
└── tasks.md             # Phase 2 output (/speckit.tasks command — NOT created here)
```

### Source Code (repository root)

```text
webapp/
├── pom.xml                            # Parent POM, groupId cloud.piranha.webapp
└── server-admin/
    ├── pom.xml                        # WAR module, piranha-webapp-server-admin
    └── src/
        ├── main/
        │   ├── java/
        │   │   └── cloud/piranha/webapp/serveradmin/
        │   │       ├── LoginFilter.java          # Authentication gate filter
        │   │       ├── LoginServlet.java         # POST /login, GET /logout
        │   │       ├── DashboardServlet.java     # GET /  → dashboard.jsp
        │   │       ├── AppLifecycleServlet.java  # POST /apps/start|stop
        │   │       ├── MemoryServlet.java        # GET /memory → memory.jsp
        │   │       ├── DeployServlet.java        # POST /deploy (multipart WAR upload)
        │   │       └── UndeployServlet.java      # POST /undeploy
        │   └── webapp/
        │       ├── WEB-INF/
        │       │   └── web.xml
        │       ├── login.jsp
        │       ├── dashboard.jsp
        │       ├── memory.jsp
        │       └── deploy.jsp
        └── test/
            └── java/
                └── cloud/piranha/webapp/serveradmin/
                    ├── LoginServletTest.java
                    ├── DashboardServletTest.java
                    ├── AppLifecycleServletTest.java
                    ├── MemoryServletTest.java
                    ├── DeployServletTest.java
                    └── UndeployServletTest.java

multi/
└── src/main/java/cloud/piranha/multi/
    └── MultiPiranha.java              # Extended: add static instance field + getInstance()
```

**Structure Decision**: Single WAR module under a new `webapp/` parent that will
host future webapp modules. A static `getInstance()` method is added directly to
`MultiPiranha` — no new class, no naming ambiguity. `MultiPiranha` already owns
`HttpWebApplicationServer` wiring and `WebAppsFeature`, making it the natural
home for the server-wide accessor.

## Complexity Tracking

*No constitution violations requiring justification.*
