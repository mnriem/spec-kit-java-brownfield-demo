# Feature Specification: Piranha Server Management UI

**Feature Branch**: `001-piranha-server-management-ui`  
**Created**: 2026-03-12  
**Status**: Draft  
**Input**: User description: "I want to be able to manage the applications hosted using the Piranha Server distribution and as such I need a web application for that I can use the manage it. It must be password protected and allow starting / stopping a web application, show JVM memory statistics, and make it possible to deploy and undeploy a web application."

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Secure Administrator Login (Priority: P1)

A server administrator opens the management UI in a web browser. They are presented with a login page requiring a username and password. Only users with valid credentials configured in the server's configuration may access the management console. After successful login, they land on the management dashboard. After inactivity or explicit logout, their session expires and they must re-authenticate.

**Why this priority**: All other features are inaccessible without authentication. Securing the management console is the non-negotiable baseline for safe server administration.

**Independent Test**: Can be fully tested by navigating to the management console URL, attempting access without credentials (must be denied), logging in with valid credentials (must succeed), and logging in with invalid credentials (must be denied). Delivers a secured entry point as a standalone MVP.

**Acceptance Scenarios**:

1. **Given** the management UI is running and the user is not authenticated, **When** the user navigates to any management page, **Then** they are redirected to the login page.
2. **Given** the login page, **When** the user submits a valid username and correct password, **Then** they are granted access to the management dashboard.
3. **Given** the login page, **When** the user submits an invalid username or incorrect password, **Then** access is denied and an appropriate error message is shown without revealing which field was incorrect.
4. **Given** an authenticated administrator, **When** they click "Logout", **Then** their session is invalidated and they are redirected to the login page.
5. **Given** an authenticated session that has been idle beyond the configured timeout, **When** the user attempts any management action, **Then** they are redirected to the login page with a session-expired message.

---

### User Story 2 - View Deployed Applications and Control Their Lifecycle (Priority: P2)

An authenticated administrator views a list of all web applications currently hosted on the Piranha Server. For each application they can see its name, context path, and current status (running or stopped). They can start a stopped application or stop a running application with a single action.

**Why this priority**: Visibility into and control over hosted applications is the core operational need. Without this, operators cannot manage application availability during maintenance or incidents.

**Independent Test**: Can be tested independently by deploying one or more pre-existing WAR files and verifying the dashboard reflects their names, context paths, and statuses. Start/stop operations can be verified by confirming status changes and confirming the application responds (or does not respond) to HTTP requests after the action. Delivers operational lifecycle control as a standalone feature.

**Acceptance Scenarios**:

1. **Given** the management dashboard, **When** it loads, **Then** it displays a list of all deployed web applications with their context path and current status (Running / Stopped).
2. **Given** a running application in the list, **When** the administrator clicks "Stop", **Then** the application transitions to Stopped status and the status indicator updates accordingly.
3. **Given** a stopped application in the list, **When** the administrator clicks "Start", **Then** the application transitions to Running status and the status indicator updates accordingly.
4. **Given** an application being stopped or started, **When** the action is in progress, **Then** the UI provides feedback that the operation is underway and disables duplicate actions until complete.
5. **Given** a lifecycle operation (start or stop) fails, **When** the result is returned, **Then** the UI displays a clear error message and the application status reflects its actual state.

---

### User Story 3 - View JVM Memory Statistics (Priority: P3)

An authenticated administrator wants a quick view of the server's current memory health. The management UI displays current JVM heap memory usage (used, committed, and maximum), non-heap memory usage, and the number of garbage collection runs. The view refreshes automatically or on demand so operators can monitor memory trends over time.

**Why this priority**: Memory health visibility allows operators to detect memory pressure early before it causes outages. It is a read-only diagnostic tool with no side effects, making it a safe, low-risk addition.

**Independent Test**: Can be tested independently as a standalone memory statistics page that shows live JVM data. Testers can verify numbers increase when applications are loaded and fall after garbage collection. Delivers useful operational insight without requiring any other management feature to be present.

**Acceptance Scenarios**:

1. **Given** the management UI, **When** the administrator navigates to the memory statistics view, **Then** they see current heap memory (used, committed, max), non-heap memory (used, committed), and garbage collection event counts.
2. **Given** the memory statistics view, **When** the administrator triggers a refresh, **Then** the displayed metrics are updated to reflect current JVM state.
3. **Given** memory usage exceeding 80% of the configured maximum, **When** the statistics are displayed, **Then** the affected metric is visually highlighted to draw attention to the elevated usage.
4. **Given** the memory statistics view is open, **When** the page is viewed, **Then** the timestamp of the last data collection is shown alongside the metrics.

---

### User Story 4 - Deploy a New Web Application (Priority: P4)

An authenticated administrator wants to add a new web application to the running Piranha Server without restarting it. They upload a WAR file through the management UI, specify the desired context path, and initiate deployment. The new application appears in the application list and starts automatically once deployed.

**Why this priority**: Hot deployment removes the need to restart the server to publish new applications, significantly reducing downtime during updates. It depends on authentication (P1) and is complementary to application lifecycle control (P2).

**Independent Test**: Can be tested by uploading a valid WAR file, confirming the new application appears in the application list as Running, and verifying the application is accessible via its context path in the browser.

**Acceptance Scenarios**:

1. **Given** the deployment form, **When** the administrator selects a valid WAR file and specifies a unique context path and clicks "Deploy", **Then** the application is deployed and appears as Running in the application list.
2. **Given** the deployment form, **When** the administrator uploads a file that is not a valid WAR archive, **Then** deployment is rejected and an appropriate validation error is shown.
3. **Given** the deployment form, **When** the administrator specifies a context path already in use by another application, **Then** deployment is rejected and the conflict is clearly communicated.
4. **Given** a WAR file being uploaded, **When** the upload or deployment fails for any reason, **Then** the server state remains unchanged (no partial deployment) and an error message explains the failure.
5. **Given** a deployment in progress, **When** the file is large, **Then** the UI provides upload progress feedback and does not time out prematurely.

---

### User Story 5 - Undeploy an Existing Web Application (Priority: P5)

An authenticated administrator wants to permanently remove a web application from the server without restarting it. They select the application from the list and initiate undeployment. The application is stopped, its resources are released, and it is removed from the deployment directory and the application list.

**Why this priority**: Undeployment is the complement of deployment and essential for clean resource management. It is the lowest priority because stopped applications already cease serving traffic; full removal is an operational hygiene step.

**Independent Test**: Can be tested by undeploying an existing application and verifying it no longer appears in the application list and is no longer accessible via its context path.

**Acceptance Scenarios**:

1. **Given** a deployed application in the list, **When** the administrator clicks "Undeploy" and confirms the action, **Then** the application is stopped, removed from the deployment directory, and no longer appears in the application list.
2. **Given** an undeployment request, **When** the operation is triggered, **Then** a confirmation prompt is shown to prevent accidental removal.
3. **Given** the management UI is itself deployed as a management application, **When** the administrator attempts to undeploy the management application itself, **Then** the action is blocked with a clear explanation that the management UI cannot be removed through itself.
4. **Given** an undeployment operation that fails, **When** the result is returned, **Then** the application remains in the list in a consistent state and an error message explains the failure.

---

### Edge Cases

- What happens when the server runs with no web applications deployed? The management dashboard shows an empty list with a helpful prompt rather than an error.
- What happens when a start or stop operation is triggered on an application that another operator has already started or stopped concurrently? The UI reflects the current real state after the operation resolves.
- What happens when a WAR file upload is interrupted halfway through? The partially uploaded file is discarded and the server state remains unchanged.
- What happens when the management UI itself loses connectivity to the server during an operation? The user is shown a connectivity error and prompted to refresh.
- What happens if a deployed application crashes or fails to start on its own? It is shown in the list with a Failed or Error status distinct from Stopped.

## Requirements *(mandatory)*

### Functional Requirements

- **FR-001**: The management UI MUST require valid credentials (username and password) before granting access to any management function.
- **FR-002**: Administrator credentials MUST be configurable via the Piranha Server configuration file without requiring recompilation or code changes.
- **FR-003**: Unauthenticated requests to any management page MUST be redirected to the login page.
- **FR-004**: Authenticated sessions MUST expire after a configurable period of inactivity, defaulting to 30 minutes.
- **FR-005**: The management dashboard MUST display a list of all currently deployed web applications including each application's name, context path, and lifecycle status (Running, Stopped, or Failed).
- **FR-006**: Administrators MUST be able to start a stopped web application from the management UI.
- **FR-007**: Administrators MUST be able to stop a running web application from the management UI.
- **FR-008**: The management UI MUST display current JVM heap memory metrics: used memory, committed memory, and maximum configured memory.
- **FR-009**: The management UI MUST display current JVM non-heap memory metrics: used memory and committed memory.
- **FR-010**: The management UI MUST display cumulative garbage collection event counts.
- **FR-011**: Memory statistics MUST be refreshable on demand by the administrator.
- **FR-012**: Administrators MUST be able to upload a WAR file and specify a context path to deploy a new web application without restarting the server.
- **FR-013**: The system MUST validate that uploaded files are valid WAR archives before attempting deployment.
- **FR-014**: The system MUST reject deployment if the specified context path is already in use by an existing application.
- **FR-015**: Administrators MUST be able to undeploy an existing web application, which stops it and removes it from the deployment directory.
- **FR-016**: Undeployment MUST require explicit confirmation to prevent accidental removal.
- **FR-017**: The management UI MUST prevent its own undeployment through the management console.
- **FR-018**: All management operations (start, stop, deploy, undeploy) MUST be logged with the acting administrator's identity, timestamp, and target application.

### Key Entities

- **Managed Application**: A web application hosted on the Piranha Server. Has a name, context path, deployment source (WAR file path), and lifecycle status (Running, Stopped, Failed).
- **Administrator**: A user authorized to access the management console. Has a username and a stored credential. Configured in the server configuration.
- **JVM Memory Snapshot**: A point-in-time capture of heap used/committed/max, non-heap used/committed, and GC event counts, along with a collection timestamp.
- **Deployment Package**: A WAR archive uploaded by an administrator for deployment. Has a filename, size, and target context path.

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: An administrator can log in and complete a start, stop, deploy, or undeploy operation within 2 minutes of opening the management console.
- **SC-002**: The application list on the dashboard reflects the current server state within 3 seconds of any lifecycle change.
- **SC-003**: Memory statistics displayed in the management UI are no more than 5 seconds stale when manually refreshed.
- **SC-004**: An unauthenticated request to any management endpoint is denied and redirected to the login page 100% of the time.
- **SC-005**: A WAR file of up to 100 MB can be deployed successfully through the management UI without errors.
- **SC-006**: All management operations (start, stop, deploy, undeploy) are captured in the server log with actor identity, timestamp, and target within 1 second of the operation completing.
- **SC-007**: The management UI remains available and usable when one or more hosted web applications are in a Failed state.

## Assumptions

- The management UI is itself deployed as a special system-level web application on the Piranha Server, accessible at a dedicated context path (e.g., `/management`).
- A single administrator account is sufficient for the initial version; multi-user administration is out of scope.
- Credentials are stored in the server's existing configuration mechanism using a hashed (not plain-text) format.
- The management UI is intended for trusted network environments (e.g., accessed over a local network or VPN); end-to-end transport encryption (HTTPS) is assumed to be provided by the server's existing HTTPS configuration.
- Memory statistics cover the entire JVM process; per-application memory breakdowns are out of scope.
- The WAR deployment mechanism persists WAR files to the server's configured webapps directory so that deployments survive server restarts.
- Starting and stopping applications does not persist state across server restarts; the server's standard startup behavior determines initial application states on restart.
