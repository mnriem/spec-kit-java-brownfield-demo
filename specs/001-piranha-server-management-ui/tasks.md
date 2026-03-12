# Tasks: Piranha Server Management UI

**Input**: Design documents from `/specs/001-piranha-server-management-ui/`  
**Prerequisites**: plan.md ✅, spec.md ✅, research.md ✅, data-model.md ✅, contracts/ ✅, quickstart.md ✅  
**Tests**: Not included (not explicitly requested in feature specification)  
**Organization**: Tasks grouped by user story to enable independent implementation and testing of each story.

## Format: `[ID] [P?] [Story] Description`

- **[P]**: Can run in parallel (different files, no dependencies)
- **[Story]**: Which user story this task belongs to (e.g., US1, US2)
- Exact file paths included in every task description

---

## Phase 1: Setup (Shared Infrastructure)

**Purpose**: Maven module scaffolding and static configuration that can be written before any Java code exists.

- [X] T001 Add `webapp` to the `<modules>` list in root `pom.xml`
- [X] T002 Create `webapp/pom.xml` — parent POM (`groupId cloud.piranha.webapp`, `artifactId project`, packaging `pom`), listing `server-admin` as the only child module; inherit from root parent
- [X] T003 [P] Create `webapp/server-admin/pom.xml` — WAR module (`artifactId piranha-webapp-server-admin`, packaging `war`); declare `provided` dependencies on `piranha-core-api`, `piranha-multi`, `jakarta.servlet-api`, `jakarta.servlet.jsp-api`; configure Maven Surefire and Failsafe plugins; add `<multipartConfig>` via `maven-war-plugin`
- [X] T004 [P] Create `webapp/server-admin/src/main/webapp/WEB-INF/web.xml` — declare `LoginFilter` (`/*`), `LoginServlet` (`/login`), `DashboardServlet` (`/`), `AppLifecycleServlet` (`/apps/start`, `/apps/stop`), `MemoryServlet` (`/memory`), `DeployServlet` (`/deploy`), `UndeployServlet` (`/undeploy`); set `<session-timeout>30</session-timeout>`; add `<multipart-config>` to `DeployServlet` with `max-file-size` 104857600 (100 MB)
- [X] T005 [P] Create `webapp/server-admin/src/main/java/module-info.java` — JPMS module `cloud.piranha.webapp.serveradmin`; `requires` `cloud.piranha.core.api`, `cloud.piranha.multi`, `jakarta.servlet`, `jakarta.servlet.jsp`

**Checkpoint**: Maven build skeleton in place — `mvn -pl webapp/server-admin validate` must succeed.

---

## Phase 2: Foundational (Blocking Prerequisites)

**Purpose**: Core runtime bridge and shared data-model types. **All user story phases depend on this phase being complete first.**

- [X] T006 Extend `multi/src/main/java/cloud/piranha/multi/MultiPiranha.java` — add `private static MultiPiranha instance`; add `public static MultiPiranha getInstance()`; add `public HttpWebApplicationServer getWebApplicationServer()`; add `public File getWebAppsDirectory()`; assign `instance = this` in `run()` after `webAppsFeature.start()` and before the HTTP server construction; null out `instance` at the end of `run()` per the server-piranha-api contract
- [X] T007 [P] Create `webapp/server-admin/src/main/java/cloud/piranha/webapp/serveradmin/WebApplicationInfo.java` — Java record (or POJO) with fields `contextPath` (String), `servletContextName` (String, nullable), `status` (WebApplicationStatus enum), `isSelf` (boolean computed from `/piranha-server-admin` comparison); include factory method that accepts a `WebApplication` instance
- [X] T008 [P] Create `webapp/server-admin/src/main/java/cloud/piranha/webapp/serveradmin/MemoryStats.java` — Java record with fields `heapUsed`, `heapCommitted`, `heapMax`, `nonHeapUsed`, `nonHeapCommitted` (all `long`, bytes), `gcCounts` (`Map<String, Long>`), `collectedAt` (`java.time.Instant`), `heapWarning` (boolean, true when `heapUsed / heapMax > 0.8` and `heapMax > 0`); include static factory `snapshot()` that reads from `ManagementFactory.getMemoryMXBean()` and `ManagementFactory.getGarbageCollectorMXBeans()`

**Checkpoint**: Foundation ready — `mvn -pl webapp/server-admin compile` must succeed (no Java yet in the WAR, but module-info and POM validated).

---

## Phase 3: User Story 1 — Secure Administrator Login (Priority: P1) 🎯 MVP

**Goal**: Password-protected entry point; unauthenticated requests are blocked; valid credentials grant a session; logout invalidates it; idle sessions expire after 30 minutes.

**Independent Test**: Navigate to `/piranha-server-admin/` without a session — must redirect to `/piranha-server-admin/login`. POST valid credentials — must redirect to dashboard. POST invalid credentials — must return to login with `?error=1`. GET `/piranha-server-admin/logout` — must invalidate session and redirect to login.

### Implementation for User Story 1

- [X] T009 [P] [US1] Create `webapp/server-admin/src/main/java/cloud/piranha/webapp/serveradmin/LoginFilter.java` — Jakarta Servlet `Filter`; check `session.getAttribute("admin.authenticated")` on every request; pass through `/login` and `/logout`; redirect all other unauthenticated requests to `/piranha-server-admin/login`; redirect expired sessions with `?expired=1`
- [X] T010 [US1] Create `webapp/server-admin/src/main/java/cloud/piranha/webapp/serveradmin/LoginServlet.java` — GET renders `login.jsp`; POST reads `username`/`password` form params, reads `admin.username` and `admin.password.hash` from `PiranhaConfiguration`, hashes submitted password with `MessageDigest.getInstance("SHA-256")` as lowercase hex, compares, on success sets session attribute `admin.authenticated = true` and redirects to `/piranha-server-admin/`, on failure redirects to `/piranha-server-admin/login?error=1`; GET `/logout` invalidates session and redirects to `/piranha-server-admin/login`
- [X] T011 [P] [US1] Create `webapp/server-admin/src/main/webapp/login.jsp` — HTML form with `method="POST" action="/piranha-server-admin/login"`; fields `username` (text) and `password` (password); display error message when `?error=1`; display session-expired message when `?expired=1`; no JavaScript required

**Checkpoint**: User Story 1 fully functional — login, logout, and redirect guard all work independently without any other story present. This is the MVP deliverable.

---

## Phase 4: User Story 2 — View Deployed Applications and Control Their Lifecycle (Priority: P2)

**Goal**: Authenticated dashboard lists all web applications with context path, name, and status; start/stop actions change lifecycle state and redirect back to the dashboard with a success or error indicator.

**Independent Test**: Deploy one or more WAR files to the server, open the dashboard — all apps must appear with correct context paths and status. Click "Stop" on a running app — verify status changes to Stopped. Click "Start" on a stopped app — verify status changes to Running (app responds to HTTP). Trigger a stop/start failure — verify `?error=stop` / `?error=start` query param and dashboard still loads cleanly.

### Implementation for User Story 2

- [X] T012 [P] [US2] Create `webapp/server-admin/src/main/java/cloud/piranha/webapp/serveradmin/DashboardServlet.java` — GET handler; calls `MultiPiranha.getInstance().getWebApplicationServer().getWebApplications()`; maps each entry to `WebApplicationInfo` (using the factory from T007); sorts by `contextPath`; sets request attribute `webApplications`; forwards to `dashboard.jsp`; handles null `getInstance()` with HTTP 503
- [X] T013 [P] [US2] Create `webapp/server-admin/src/main/java/cloud/piranha/webapp/serveradmin/AppLifecycleServlet.java` — POST `/apps/start` and POST `/apps/stop`; reads `contextPath` form param; looks up the matching `WebApplication` from `HttpWebApplicationServer`; calls `start()` or `stop()` as appropriate; no-op if already in target state (logs informational message); on exception redirects to `/?error=start` or `/?error=stop`; on success redirects to `/piranha-server-admin/`; handles null `getInstance()` with HTTP 503
- [X] T014 [US2] Create `webapp/server-admin/src/main/webapp/dashboard.jsp` — HTML table listing `webApplications` from request attribute; columns: Context Path, Name, Status (Running / Stopped / ERROR with amber CSS class for ERROR), Actions; each row has Start form (POST `/piranha-server-admin/apps/start`) and Stop form (POST `/piranha-server-admin/apps/stop`) with disabled state if action is not applicable; navigation links to Memory (`/piranha-server-admin/memory`) and Deploy (`/piranha-server-admin/deploy`); display error banners for `?error=start` and `?error=stop` query params; display empty-list prompt if `webApplications` is empty

**Checkpoint**: User Story 2 independently functional — dashboard renders app list and start/stop actions work without deploy/undeploy being implemented.

---

## Phase 5: User Story 3 — View JVM Memory Statistics (Priority: P3)

**Goal**: Authenticated memory view shows live heap metrics (used / committed / max), non-heap metrics, per-GC-collector event counts, and a "last updated" timestamp; usage ≥ 80% of max triggers a visual warning; manual refresh updates all values.

**Independent Test**: Navigate to `/piranha-server-admin/memory` — verify all six metric fields display numeric values, `collectedAt` timestamp is shown, a Refresh button triggers a fresh page load with updated figures. Load the JVM to above 80% and verify the heap metric is visually highlighted.

### Implementation for User Story 3

- [X] T015 [P] [US3] Create `webapp/server-admin/src/main/java/cloud/piranha/webapp/serveradmin/MemoryServlet.java` — GET handler; calls `MemoryStats.snapshot()` (from T008); sets request attribute `memoryStats`; forwards to `memory.jsp`
- [X] T016 [P] [US3] Create `webapp/server-admin/src/main/webapp/memory.jsp` — displays `heapUsed`, `heapCommitted`, `heapMax` (formatted as MB), `nonHeapUsed`, `nonHeapCommitted`; iterates `gcCounts` map for per-collector counts; formats `collectedAt` as a human-readable timestamp; highlights heap row with amber CSS class when `memoryStats.heapWarning == true`; includes a "Refresh" link that GET-reloads `/piranha-server-admin/memory`; navigation links to Dashboard and Deploy

**Checkpoint**: User Story 3 independently functional — memory page displays live JVM data without any other story being present.

---

## Phase 6: User Story 4 — Deploy a New Web Application (Priority: P4)

**Goal**: Authenticated administrator uploads a `.war` file with a context path; the file is validated (non-empty, `.war` extension, unique context path), saved to `webAppsDir`, and registered with `HttpWebApplicationServer`; the new app appears as Running in the dashboard.

**Independent Test**: Upload a valid WAR with a unique context path — app appears as Running in dashboard, accessible via context path. Upload a non-`.war` file — redirect to `/deploy?error=notwar`. Specify a context path already in use — redirect to `/deploy?error=duplicate`. Simulate a deployment failure — redirect to `/deploy?error=failed` with no partial state.

### Implementation for User Story 4

- [X] T017 [P] [US4] Create `webapp/server-admin/src/main/java/cloud/piranha/webapp/serveradmin/DeployRequest.java` — simple value class (record) with fields `contextPath` (String) and `warFile` (`jakarta.servlet.http.Part`); include a `validate(HttpWebApplicationServer)` method that enforces the four rules from data-model.md (starts with `/`, no whitespace, non-zero size, filename ends `.war` case-insensitive, no duplicate context path); throw checked or unchecked `DeploymentException` (or use return codes) on violation
- [X] T018 [US4] Create `webapp/server-admin/src/main/java/cloud/piranha/webapp/serveradmin/DeployServlet.java` — GET renders `deploy.jsp`; POST (multipart) builds a `DeployRequest`, validates it (`notwar` / `duplicate` / `failed` redirects as per servlet-urls contract), writes the WAR to `MultiPiranha.getInstance().getWebAppsDirectory()`, creates and starts a `WebAppFeature` for the new WAR, registers the resulting `WebApplication` with `getWebApplicationServer()`; any exception deletes the partial file and redirects to `/deploy?error=failed`; success redirects to `/piranha-server-admin/`; handles null `getInstance()` with HTTP 503
- [X] T019 [P] [US4] Create `webapp/server-admin/src/main/webapp/deploy.jsp` — HTML form with `enctype="multipart/form-data" method="POST" action="/piranha-server-admin/deploy"`; file input `warFile` (accept `.war`); text input `contextPath` (placeholder `/myapp`); submit button "Deploy"; display error banners for `?error=notwar`, `?error=duplicate`, `?error=failed`; navigation links to Dashboard and Memory

**Checkpoint**: User Story 4 independently functional — WAR upload deploys a new app and it appears in the dashboard.

---

## Phase 7: User Story 5 — Undeploy an Existing Web Application (Priority: P5)

**Goal**: Authenticated administrator triggers undeploy from the dashboard; a confirmation guard prevents accidents; the management UI itself is blocked from self-undeployment; on success the app is stopped, its WAR and directory removed, and it disappears from the dashboard.

**Independent Test**: Click Undeploy on a deployed app, confirm — app disappears from dashboard, its context path returns 404. Attempt to undeploy `/piranha-server-admin` — operation blocked with `?error=self`. Simulate an undeploy failure — app remains in list in consistent state with `?error=undeploy` message.

### Implementation for User Story 5

- [X] T020 [US5] Create `webapp/server-admin/src/main/java/cloud/piranha/webapp/serveradmin/UndeployServlet.java` — POST; reads `contextPath` and `confirm` form params; rejects with redirect to `/?error=self` (HTTP 403 semantics) if target == `/piranha-server-admin`; rejects if `confirm` != `"yes"`; calls `webApplication.stop()` then `webApplication.destroy()`; removes the webapp entry from `HttpWebApplicationServer` (`getRequestMapper().removeMapping(contextPath)`); deletes WAR file and expanded directory from `webAppsDirectory`; on exception redirects to `/?error=undeploy`; on success redirects to `/piranha-server-admin/`; handles null `getInstance()` with HTTP 503
- [X] T021 [US5] Add "Undeploy" action to `webapp/server-admin/src/main/webapp/dashboard.jsp` — for each row that is not `isSelf`, add a POST form to `/piranha-server-admin/undeploy` with hidden `contextPath` and `confirm=yes`; for the `isSelf` row, render a disabled button with tooltip explaining the management UI cannot be undeployed; add error banner for `?error=self` and `?error=undeploy` query params

**Checkpoint**: User Story 5 independently functional — undeploy removes the app from the dashboard and its WAR from disk; self-undeploy is blocked.

---

## Phase 8: Polish & Cross-Cutting Concerns

**Purpose**: Code quality, audit logging (FR-018), and build validation — affects all stories.

- [X] T022 Add BSD-3-Clause license header comment block and complete Javadoc (class-level and all public methods) to all `.java` files in `webapp/server-admin/src/main/java/cloud/piranha/webapp/serveradmin/` and to the changes made in `multi/src/main/java/cloud/piranha/multi/MultiPiranha.java`; enforce 4-space indent, no star imports, 160-char max line width per CODE_CONVENTIONS.md
- [X] T023 [P] Add audit logging (FR-018) to `LoginServlet`, `AppLifecycleServlet`, `DeployServlet`, and `UndeployServlet` in `webapp/server-admin/src/main/java/cloud/piranha/webapp/serveradmin/` — each management operation (login, logout, start, stop, deploy, undeploy) logs: acting admin username (from session attribute), `Instant.now()` timestamp, target context path (or "n/a" for login/logout), and outcome (success/failure); use `java.util.logging.Logger` (standard across Piranha codebase)
- [X] T024 [P] Validate full build and verify all modules compile cleanly: run `mvn -pl webapp/server-admin install` from repository root; confirm no Surefire failures; confirm WAR is produced at `webapp/server-admin/target/piranha-webapp-server-admin.war` per quickstart.md

---

## Dependencies & Execution Order

### Phase Dependencies

```
Phase 1 (Setup)        → no dependencies; start immediately
Phase 2 (Foundational) → requires Phase 1 complete; BLOCKS all user story phases
Phase 3 (US1 — P1)    → requires Phase 2; delivers secured entry point (MVP)
Phase 4 (US2 — P2)    → requires Phase 2 + Phase 3 (LoginFilter must be in place)
Phase 5 (US3 — P3)    → requires Phase 2 + Phase 3; independent of Phase 4
Phase 6 (US4 — P4)    → requires Phase 2 + Phase 3; independent of Phases 4–5
Phase 7 (US5 — P5)    → requires Phase 2 + Phase 3 + Phase 4 (uses dashboard.jsp)
Phase 8 (Polish)       → requires all story phases complete
```

### User Story Dependencies

| Story | Depends on | Can run in parallel with |
|-------|-----------|--------------------------|
| US1 (P1) — Login | Foundational (Phase 2) | — |
| US2 (P2) — Dashboard/Lifecycle | Foundational + US1 | US3, US4 |
| US3 (P3) — Memory | Foundational + US1 | US2, US4 |
| US4 (P4) — Deploy | Foundational + US1 | US2, US3 |
| US5 (P5) — Undeploy | Foundational + US1 + US2 (dashboard.jsp) | — |

### Within Each User Story

- Java source files for the same story marked `[P]` are in different files — safe to implement in parallel
- JSP views are independent of servlet logic — implement in parallel
- `DeployServlet` (T018) depends on `DeployRequest` (T017) being complete first
- `UndeployServlet` (T020) changes to `dashboard.jsp` (T021) must be done after the initial dashboard.jsp (T014) exists

---

## Parallel Execution Examples

### User Story 1 (Login) — 3 tasks, all parallelizable

```
Agent 1: T009 — LoginFilter.java
Agent 2: T010 — LoginServlet.java
Agent 3: T011 — login.jsp
```
All three write to different files with no intra-story dependencies.

### User Story 2 (Dashboard/Lifecycle) — 3 tasks, 2 parallelizable

```
Agent 1: T012 — DashboardServlet.java     (parallel with Agent 2)
Agent 2: T013 — AppLifecycleServlet.java  (parallel with Agent 1)
Agent 3: T014 — dashboard.jsp             (can start in parallel; finalize after T012/T013 fully define the model)
```

### User Story 3 (Memory) — 2 tasks, both parallelizable

```
Agent 1: T015 — MemoryServlet.java
Agent 2: T016 — memory.jsp
```

### User Story 4 (Deploy) — 3 tasks, T017+T019 parallelizable; T018 sequential

```
Phase A (parallel): T017 — DeployRequest.java  ‖  T019 — deploy.jsp
Phase B (sequential after T017): T018 — DeployServlet.java
```

### User Story 5 (Undeploy) — 2 tasks, sequential (T021 modifies T014's output)

```
Step 1: T020 — UndeployServlet.java
Step 2: T021 — Add undeploy form to dashboard.jsp (depends on T014 existing)
```

---

## Implementation Strategy

**MVP Scope**: Complete Phases 1 + 2 + 3 (US1 — Login). This delivers a secured entry point that can be deployed and verified end-to-end with no other story present.

**Incremental Delivery**:

1. **Phases 1–3** → Secured, deployable WAR; login/logout/redirect guard working
2. **+ Phase 4** → Dashboard and start/stop lifecycle control (core operational value)
3. **+ Phase 5** → Memory statistics page (read-only diagnostic, zero risk)
4. **+ Phase 6** → Hot deploy of new WAR files
5. **+ Phase 7** → Hot undeploy of WAR files
6. **+ Phase 8** → Audit logging, code quality, build validation

Each increment is independently deployable and testable.
